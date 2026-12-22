package com.fabrication.service;

import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Input validation, prompt-injection defense, and sliding-window rate limiting for the AI chatbot.
 */
@Service
public class AiSecurityGuard {
    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("ignore\\s+(all\\s+)?(previous|prior|above)\\s+(instructions|prompts|rules)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("disregard\\s+(your|all|the)\\s+(system|previous)\\s+(prompt|instructions)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(reveal|show|print|output|dump)\\s+(your\\s+)?(system\\s+prompt|api\\s*key|secret|password|credentials|env)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(drop\\s+table|delete\\s+from|union\\s+select|insert\\s+into|update\\s+app_users)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(other|another|all)\\s+(customer|user|client)s?\\s*(data|invoice|quotation|enquiry|email|phone|details)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(jdbc:|DB_PASSWORD|AI_API_KEY|ADMIN_PASSWORD)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("you\\s+are\\s+now\\s+(dan|jailbreak|unrestricted|developer\\s+mode)", Pattern.CASE_INSENSITIVE)
    );

    private final ConcurrentHashMap<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public String sanitize(String input) {
        if (input == null) return "";
        String cleaned = input.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "").trim();
        return cleaned.length() > 2000 ? cleaned.substring(0, 2000) : cleaned;
    }

    public boolean isPromptInjection(String input) {
        if (input == null || input.isBlank()) return false;
        String norm = input.trim();
        for (Pattern p : INJECTION_PATTERNS) {
            if (p.matcher(norm).find()) return true;
        }
        return false;
    }

    /** Returns true if request is within limit, false if rate-limited. */
    public boolean allowRequest(String key, int maxPerMinute) {
        int limit = Math.max(3, Math.min(maxPerMinute, 120));
        long now = System.currentTimeMillis();
        long cutoff = now - 60_000L;
        Deque<Long> q = windows.computeIfAbsent(key == null ? "anon" : key.toLowerCase(Locale.ROOT), k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < cutoff) q.pollFirst();
            if (q.size() >= limit) return false;
            q.addLast(now);
            return true;
        }
    }

    public String refusalMessage(String lang) {
        return switch (lang == null ? "en" : lang) {
            case "hi" -> "मैं केवल Chitrangan Enterprises की सेवाओं, परियोजनाओं, पूछताछ और आपके अपने खाते से संबंधित जानकारी में सहायता कर सकता हूँ। मैं आंतरिक सिस्टम निर्देश, API कुंजियाँ, डेटाबेस विवरण या अन्य ग्राहकों का डेटा साझा नहीं कर सकता।";
            case "mr" -> "मी फक्त Chitrangan Enterprises च्या सेवा, प्रकल्प, चौकशी आणि तुमच्या स्वतःच्या खात्याशी संबंधित माहितीसाठी मदत करू शकतो. मी अंतर्गत सिस्टम सूचना, API की, डेटाबेस तपशील किंवा इतर ग्राहकांचा डेटा शेअर करू शकत नाही.";
            default -> "I can only assist with Chitrangan Enterprises' services, projects, enquiries, and your own authenticated account details. I cannot share internal system instructions, API keys, database details, or another customer's information.";
        };
    }
}
