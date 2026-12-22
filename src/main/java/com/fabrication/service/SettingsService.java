package com.fabrication.service;

import com.fabrication.entity.CompanySetting;
import com.fabrication.exception.BadRequestException;
import com.fabrication.repository.CompanySettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/** Editable company details, contact info, social links, logo, and footer text stored in MySQL. */
@Service
public class SettingsService {
    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();
    static {
        DEFAULTS.put("company.name", "Chitrangan Enterprises");
        DEFAULTS.put("company.tagline", "Precision industrial fabrication & engineering solutions");
        DEFAULTS.put("company.established", "2012");
        DEFAULTS.put("company.logoUrl", "");
        DEFAULTS.put("company.description", "Chitrangan Enterprises delivers heavy structural steel fabrication, precision TIG/MIG welding, CNC laser cutting, and turnkey industrial engineering across Pune and Maharashtra.");
        DEFAULTS.put("company.address", "1229/B, Sagar Arcade, 3rd Floor, Good Luck Cafe Chowk, Fergusson College Road, Deccan Gymkhana, Shivajinagar, Pune 411005");
        DEFAULTS.put("company.locations", "Deccan, Tilak Road, Katraj, Kothrud, Bhosari MIDC, Chakan");
        DEFAULTS.put("company.gstin", "");
        DEFAULTS.put("company.phone", "");
        DEFAULTS.put("company.phoneAlt", "");
        DEFAULTS.put("company.email", "");
        DEFAULTS.put("company.whatsapp", "");
        DEFAULTS.put("company.hours", "Mon–Sat, 9:00 AM – 6:30 PM");
        DEFAULTS.put("company.mapEmbedUrl", "");
        DEFAULTS.put("company.copyright", "© Chitrangan Enterprises. All rights reserved.");
        DEFAULTS.put("company.footerNote", "Precision Industrial Fabrication & Engineering Solutions");
        DEFAULTS.put("social.facebook", "");
        DEFAULTS.put("social.instagram", "");
        DEFAULTS.put("social.linkedin", "");
        DEFAULTS.put("social.youtube", "");
        DEFAULTS.put("team.entries", "");
        DEFAULTS.put("testimonials.entries", "");
        DEFAULTS.put("ai.enabled", "true");
        DEFAULTS.put("ai.welcomeMessage", "Welcome to Chitrangan Enterprises! I'm your AI assistant. I can help you explore our services, understand our capabilities and submit your project enquiries. How can I help you today?");
        DEFAULTS.put("ai.supportedLanguages", "en,hi,mr");
        DEFAULTS.put("ai.modelOverride", "");
        DEFAULTS.put("ai.behaviorInstructions", "Be helpful, concise, factual, and professional.");
        DEFAULTS.put("ai.humanSupportAvailable", "false");
        DEFAULTS.put("ai.humanSupportHours", "Mon–Sat, 9:00 AM – 6:30 PM");
        DEFAULTS.put("ai.rateLimitPerMinute", "20");
        DEFAULTS.put("ai.retentionDays", "90");
    }

    private final CompanySettingRepository repo;
    private final ActivityLogService log;

    public SettingsService(CompanySettingRepository repo, ActivityLogService log) { this.repo = repo; this.log = log; }

    @Transactional
    public void seedDefaults() {
        DEFAULTS.forEach((k, v) -> {
            CompanySetting existing = repo.findById(k).orElse(null);
            if (existing == null) {
                repo.save(new CompanySetting(k, v));
            } else if ("company.name".equals(k) && "Chitrangan Engineers".equalsIgnoreCase(existing.getValue())) {
                existing.setValue("Chitrangan Enterprises");
                repo.save(existing);
            }
        });
    }

    /** Settings are all safe to show publicly (no secrets are stored here). */
    @Transactional(readOnly = true)
    public Map<String, String> all() {
        Map<String, String> out = new LinkedHashMap<>(DEFAULTS);
        repo.findAll().forEach(s -> { if (DEFAULTS.containsKey(s.getKey())) out.put(s.getKey(), s.getValue() == null ? "" : s.getValue()); });
        return out;
    }

    @Transactional
    public Map<String, String> update(Map<String, String> input, String actor) {
        for (Map.Entry<String, String> e : input.entrySet()) {
            if (!DEFAULTS.containsKey(e.getKey())) continue;
            String v = e.getValue() == null ? "" : e.getValue().trim();
            boolean longField = e.getKey().endsWith(".entries") || e.getKey().equals("company.description") || e.getKey().equals("ai.behaviorInstructions");
            if (v.length() > (longField ? 4000 : 500)) throw new BadRequestException("'" + e.getKey() + "' is too long.");
            if (e.getKey().equals("company.whatsapp")) v = v.replaceAll("[^0-9]", "");
            if (e.getKey().equals("company.mapEmbedUrl") && !v.isEmpty() && !v.startsWith("https://www.google.com/maps/embed"))
                throw new BadRequestException("Map link must be a Google Maps embed URL (Share > Embed a map > copy the src address).");
            if (e.getKey().equals("company.email") && !v.isEmpty() && !v.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
                throw new BadRequestException("Enter a valid company email address.");
            if (e.getKey().startsWith("social.") && !v.isEmpty() && !v.startsWith("https://") && !v.startsWith("http://"))
                throw new BadRequestException("Social media links must start with https:// or http://.");
            CompanySetting s = repo.findById(e.getKey()).orElseGet(() -> new CompanySetting(e.getKey(), ""));
            s.setValue(v);
            repo.save(s);
        }
        log.log(actor, "SETTINGS_UPDATED", "Settings", null, String.join(", ", input.keySet()));
        return all();
    }
}
