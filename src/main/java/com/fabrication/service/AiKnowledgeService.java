package com.fabrication.service;

import com.fabrication.dto.AiDtos.SourceRef;
import com.fabrication.entity.*;
import com.fabrication.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Dynamic RAG Knowledge Retrieval built directly from live MySQL records and published CMS content.
 * Whenever an admin updates Company Info, Services, Gallery, FAQs, Announcements, or Knowledge Sources,
 * the chatbot immediately reflects those updates without any prompt hardcoding.
 */
@Service
public class AiKnowledgeService {
    public record KnowledgeChunk(String title, String category, String content, String url) {}
    public record RetrievalResult(List<KnowledgeChunk> chunks, List<SourceRef> refs, int topScore) {}

    private final SettingsService settings;
    private final CmsService cms;
    private final ServiceCategoryRepository categories;
    private final ServiceItemRepository services;
    private final GalleryItemRepository gallery;
    private final FaqItemRepository faqs;
    private final AnnouncementRepository announcements;
    private final AiKnowledgeSourceRepository customSources;

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "are", "but", "not", "you", "your", "can", "how", "what", "who",
            "where", "when", "with", "that", "this", "from", "have", "about", "tell", "give", "want",
            "need", "please", "does", "will", "there", "our", "his", "her", "its", "they", "them",
            "hai", "kya", "aap", "aapka", "ahe", "aahe", "tumhi", "tumcha"
    );

    // Cross-language keyword expansion so Hindi/Marathi queries retrieve English MySQL content cleanly.
    private static final Map<String, List<String>> MULTILINGUAL_SYNONYMS = Map.ofEntries(
            Map.entry("सेवा", List.of("service", "services", "fabrication", "cnc", "welding")),
            Map.entry("सेवाएं", List.of("service", "services", "fabrication")),
            Map.entry("पता", List.of("address", "location", "office", "pune", "contact")),
            Map.entry("संपर्क", List.of("contact", "phone", "email", "whatsapp", "address")),
            Map.entry("समय", List.of("hours", "working", "timing", "open")),
            Map.entry("वेळ", List.of("hours", "working", "timing", "open")),
            Map.entry("कोटेशन", List.of("quotation", "quote", "enquiry", "estimate")),
            Map.entry("दर", List.of("price", "quotation", "quote", "cost")),
            Map.entry("किंमत", List.of("price", "quotation", "quote", "cost")),
            Map.entry("प्रकल्प", List.of("project", "projects", "gallery", "completed")),
            Map.entry("परियोजना", List.of("project", "projects", "gallery", "completed")),
            Map.entry("कंपनी", List.of("company", "about", "history", "mission", "vision")),
            Map.entry("माहिती", List.of("about", "company", "services", "contact")),
            Map.entry("जानकारी", List.of("about", "company", "services", "contact")),
            Map.entry("pata", List.of("address", "location", "office", "contact")),
            Map.entry("sampark", List.of("contact", "phone", "email", "whatsapp")),
            Map.entry("seva", List.of("service", "services")),
            Map.entry("prakalp", List.of("project", "projects", "gallery"))
    );

    public AiKnowledgeService(SettingsService settings, CmsService cms,
                              ServiceCategoryRepository categories, ServiceItemRepository services,
                              GalleryItemRepository gallery, FaqItemRepository faqs,
                              AnnouncementRepository announcements, AiKnowledgeSourceRepository customSources) {
        this.settings = settings;
        this.cms = cms;
        this.categories = categories;
        this.services = services;
        this.gallery = gallery;
        this.faqs = faqs;
        this.announcements = announcements;
        this.customSources = customSources;
    }

    @Transactional(readOnly = true)
    public List<KnowledgeChunk> buildAllChunks() {
        List<KnowledgeChunk> list = new ArrayList<>();
        Map<String, String> s = settings.all();
        String cname = nonBlank(s.get("company.name"), "Company");

        // 1. Company Identity & Contact Info (live from MySQL company_settings)
        StringBuilder contact = new StringBuilder();
        contact.append("Company Name: ").append(cname).append("\n");
        appendIf(contact, "Tagline", s.get("company.tagline"));
        appendIf(contact, "Established", s.get("company.established"));
        appendIf(contact, "Description", s.get("company.description"));
        appendIf(contact, "Address", s.get("company.address"));
        appendIf(contact, "Locations Served", s.get("company.locations"));
        appendIf(contact, "Primary Phone", s.get("company.phone"));
        appendIf(contact, "Alternate Phone", s.get("company.phoneAlt"));
        appendIf(contact, "Email", s.get("company.email"));
        appendIf(contact, "WhatsApp", s.get("company.whatsapp"));
        appendIf(contact, "Working Hours", s.get("company.hours"));
        appendIf(contact, "GSTIN", s.get("company.gstin"));
        list.add(new KnowledgeChunk(cname + " — Company & Contact Details", "Company Info", contact.toString(), "/contact.html"));

        // 2. Published About Us CMS block
        Map<String, Object> about = cms.publicPayload(false).about();
        if (about != null && !about.isEmpty()) {
            StringBuilder ab = new StringBuilder();
            appendIf(ab, "Introduction", str(about.get("intro")));
            appendIf(ab, "History", str(about.get("history")));
            appendIf(ab, "Mission", str(about.get("mission")));
            appendIf(ab, "Vision", str(about.get("vision")));
            appendIf(ab, "Achievements", str(about.get("achievements")));
            appendIf(ab, "Certifications", str(about.get("certifications")));
            appendIf(ab, "Infrastructure & Facilities", str(about.get("infrastructure")));
            appendIf(ab, "Team", str(about.get("teamIntro")));
            if (!ab.isEmpty()) {
                list.add(new KnowledgeChunk("About " + cname + " & Facilities", "About Us", ab.toString(), "/about.html"));
            }
        }

        // 3. Process & Enquiry / Quotation Guidance
        list.add(new KnowledgeChunk(
                "Enquiry & Quotation Process",
                "Process",
                "Customers can submit an enquiry through this AI assistant (after confirming a summary), via the Request a Quotation page (/quote.html), or by contacting our team. " +
                "All pricing is custom and quotation-based after reviewing drawings, materials, and site requirements. " +
                "The assistant does not invent or guarantee exact prices or delivery dates.",
                "/quote.html"));

        // 4. Service Categories & Active Services
        List<ServiceCategory> cats = categories.findByActiveTrueOrderBySortOrderAscNameAsc();
        Map<Long, List<ServiceItem>> svcByCat = services.findByActiveTrueOrderBySortOrderAscNameAsc()
                .stream().collect(Collectors.groupingBy(it -> it.getCategory().getId()));
        for (ServiceCategory c : cats) {
            List<ServiceItem> items = svcByCat.getOrDefault(c.getId(), List.of());
            StringBuilder sb = new StringBuilder();
            sb.append("Service Category: ").append(c.getName()).append("\n");
            appendIf(sb, "Category Description", c.getDescription());
            if (!items.isEmpty()) {
                sb.append("Active Services:\n");
                for (ServiceItem it : items) {
                    sb.append("- ").append(it.getName());
                    if (it.getDescription() != null && !it.getDescription().isBlank()) {
                        sb.append(": ").append(it.getDescription().trim());
                    }
                    sb.append("\n");
                }
            }
            list.add(new KnowledgeChunk("Services: " + c.getName(), "Services", sb.toString(), "/services.html#" + c.getSlug()));
        }

        // 5. Published Project Gallery
        List<GalleryItem> proj = gallery.findByPublishedTrueOrderByFeaturedDescCreatedAtDesc();
        if (!proj.isEmpty()) {
            StringBuilder sb = new StringBuilder("Completed & Featured Projects:\n");
            for (GalleryItem g : proj.stream().limit(15).toList()) {
                sb.append("- ").append(g.getTitle()).append(" [").append(g.getCategory()).append("]");
                if (g.getCompletionStatus() != null) sb.append(" (").append(g.getCompletionStatus()).append(")");
                if (g.getDescription() != null && !g.getDescription().isBlank()) sb.append(": ").append(g.getDescription().trim());
                sb.append("\n");
            }
            list.add(new KnowledgeChunk("Completed Projects Gallery", "Projects", sb.toString(), "/projects.html"));
        }

        // 6. Published FAQs
        for (FaqItem q : faqs.findByPublishedTrueOrderBySortOrderAscIdDesc()) {
            list.add(new KnowledgeChunk(
                    "FAQ: " + q.getQuestion(),
                    "FAQ",
                    "Q: " + q.getQuestion() + "\nA: " + q.getAnswer(),
                    "/index.html#faqSection"));
        }

        // 7. Active Announcements
        for (Announcement a : announcements.findByActiveTrueOrderByCreatedAtDesc()) {
            list.add(new KnowledgeChunk(
                    "Announcement: " + a.getTitle(),
                    "Announcement",
                    a.getTitle() + " - " + a.getMessage(),
                    a.getLinkUrl() != null && !a.getLinkUrl().isBlank() ? a.getLinkUrl() : "/index.html"));
        }

        // 8. Admin-managed custom AI Knowledge Sources
        for (AiKnowledgeSource ks : customSources.findByActiveTrueOrderByUpdatedAtDesc()) {
            list.add(new KnowledgeChunk(
                    ks.getTitle(),
                    ks.getCategory(),
                    ks.getContent(),
                    ks.getSourceUrl() != null && !ks.getSourceUrl().isBlank() ? ks.getSourceUrl() : "/index.html"));
        }

        return list;
    }

    @Transactional(readOnly = true)
    public RetrievalResult retrieve(String query, int maxChunks) {
        List<KnowledgeChunk> all = buildAllChunks();
        if (all.isEmpty()) return new RetrievalResult(List.of(), List.of(), 0);

        Set<String> terms = expandTerms(query);
        record Scored(KnowledgeChunk chunk, int score) {}
        List<Scored> scored = new ArrayList<>();

        for (KnowledgeChunk c : all) {
            int score = 0;
            String titleLower = c.title().toLowerCase(Locale.ROOT);
            String catLower = c.category().toLowerCase(Locale.ROOT);
            String bodyLower = c.content().toLowerCase(Locale.ROOT);

            // Always give slight baseline to Company Info so the assistant always knows company identity
            if ("Company Info".equals(c.category())) score += 2;

            for (String term : terms) {
                if (titleLower.contains(term)) score += 6;
                if (catLower.contains(term)) score += 4;
                if (bodyLower.contains(term)) score += 2;
            }
            scored.add(new Scored(c, score));
        }

        scored.sort((a, b) -> Integer.compare(b.score(), a.score()));
        int topScore = scored.get(0).score();
        List<KnowledgeChunk> picked = scored.stream()
                .limit(Math.max(1, maxChunks))
                .filter(s -> s.score() > 0 || scored.indexOf(s) == 0)
                .map(Scored::chunk)
                .toList();
        List<SourceRef> refs = picked.stream()
                .map(c -> new SourceRef(c.title(), c.category(), c.url()))
                .distinct()
                .toList();
        return new RetrievalResult(picked, refs, topScore);
    }

    private Set<String> expandTerms(String query) {
        Set<String> out = new LinkedHashSet<>();
        if (query == null || query.isBlank()) return out;
        String lower = query.toLowerCase(Locale.ROOT);
        for (String raw : lower.split("[^\\p{L}\\p{N}]+")) {
            if (raw.length() < 2 || STOP_WORDS.contains(raw)) continue;
            out.add(raw);
            List<String> syns = MULTILINGUAL_SYNONYMS.get(raw);
            if (syns != null) out.addAll(syns);
        }
        for (Map.Entry<String, List<String>> e : MULTILINGUAL_SYNONYMS.entrySet()) {
            if (lower.contains(e.getKey())) out.addAll(e.getValue());
        }
        return out;
    }

    private static void appendIf(StringBuilder sb, String label, String val) {
        if (val != null && !val.isBlank()) sb.append(label).append(": ").append(val.trim()).append("\n");
    }

    private static String nonBlank(String val, String fallback) {
        return val != null && !val.isBlank() ? val.trim() : fallback;
    }

    private static String str(Object o) {
        if (o == null) return "";
        if (o instanceof Collection<?> col) {
            return col.stream().map(String::valueOf).collect(Collectors.joining("; "));
        }
        return String.valueOf(o);
    }
}
