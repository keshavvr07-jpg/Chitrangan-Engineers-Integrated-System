package com.fabrication.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Detects English, Hindi (Devanagari or Hinglish), and Marathi (Devanagari or Minglish).
 * Preserves explicit user selection when provided and valid.
 */
@Service
public class AiLanguageService {
    private static final Set<String> SUPPORTED = Set.of("en", "hi", "mr");

    private static final List<String> MARATHI_DEV = List.of(
            "आहे", "आहेत", "नाही", "तुम्ही", "तुमची", "तुमचा", "माहिती", "सेवा", "आमचे", "कंपनी",
            "करायचे", "पाहिजे", "किती", "कुठे", "सांगा", "संपर्क", "प्रकल्प", "कोटेशन", "हवे", "द्या", "बदल", "मध्ये"
    );
    private static final List<String> HINDI_DEV = List.of(
            "है", "हैं", "नहीं", "आप", "आपकी", "आपका", "जानकारी", "सेवाएं", "हमारी", "चाहिए",
            "करना", "कितना", "कहां", "कहाँ", "बताइए", "बताओ", "संपर्क", "मुझे", "क्या", "कैसे"
    );
    private static final List<String> MARATHI_LATIN = List.of(
            "ahe", "aahe", "ahet", "nahi", "tumhi", "tumchi", "tumcha", "mahiti", "aamchi", "amchi",
            "pahije", "kasa", "kase", "kuthe", "sanga", "hava", "havi", "baddal", "karaycha", "mala"
    );
    private static final List<String> HINDI_LATIN = List.of(
            "hai", "hain", "kya", "kaise", "mujhe", "mera", "aapka", "aapki", "chahiye", "batao",
            "bataiye", "kitna", "kahan", "karna", "hamari", "janakari", "sampark"
    );

    public String resolveLanguage(String userMessage, String explicitLang, String previousLang) {
        if (explicitLang != null && !explicitLang.isBlank() && !"auto".equalsIgnoreCase(explicitLang)) {
            String norm = explicitLang.trim().toLowerCase(Locale.ROOT);
            if (SUPPORTED.contains(norm)) return norm;
        }
        String detected = detect(userMessage);
        if (detected != null) return detected;
        if (previousLang != null && SUPPORTED.contains(previousLang.toLowerCase(Locale.ROOT))) {
            return previousLang.toLowerCase(Locale.ROOT);
        }
        return "en";
    }

    public String detect(String text) {
        if (text == null || text.isBlank()) return null;
        String t = text.trim();
        String lower = t.toLowerCase(Locale.ROOT);

        // Strong Marathi-specific Devanagari character 'ळ'
        if (t.indexOf('ळ') >= 0) return "mr";

        boolean hasDevanagari = t.chars().anyMatch(ch -> ch >= 0x0900 && ch <= 0x097F);
        if (hasDevanagari) {
            int mrScore = countContains(t, MARATHI_DEV);
            int hiScore = countContains(t, HINDI_DEV);
            if (mrScore > hiScore) return "mr";
            if (hiScore > 0) return "hi";
            return "hi";
        }

        String[] tokens = lower.split("[^a-z]+");
        int mrLatin = 0, hiLatin = 0;
        for (String tok : tokens) {
            if (MARATHI_LATIN.contains(tok)) mrLatin++;
            if (HINDI_LATIN.contains(tok)) hiLatin++;
        }
        if (mrLatin >= 2 || (mrLatin > hiLatin && mrLatin > 0)) return "mr";
        if (hiLatin >= 2 || (hiLatin > mrLatin && hiLatin > 0)) return "hi";
        if (tokens.length <= 2) return null;
        return "en";
    }

    public String languageLabel(String code) {
        return switch (code == null ? "en" : code) {
            case "hi" -> "Hindi (हिन्दी) — reply naturally in Hindi matching the user's style (Devanagari or Hinglish)";
            case "mr" -> "Marathi (मराठी) — reply naturally in Marathi matching the user's style (Devanagari or Minglish)";
            default -> "English";
        };
    }

    private int countContains(String text, List<String> words) {
        int c = 0;
        for (String w : words) if (text.contains(w)) c++;
        return c;
    }
}
