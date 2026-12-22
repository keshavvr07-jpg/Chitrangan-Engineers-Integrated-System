package com.fabrication.service;

import com.fabrication.dto.CmsDtos.*;
import com.fabrication.entity.*;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Manages all editable public website content stored in MySQL: Media Library, Testimonials, FAQs, Announcements, and Page Blocks (draft & published). */
@Service
public class CmsService {
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final MediaAssetRepository mediaRepo;
    private final TestimonialRepository testimonialRepo;
    private final FaqItemRepository faqRepo;
    private final AnnouncementRepository announcementRepo;
    private final CmsPageBlockRepository blockRepo;
    private final FileStorageService storage;
    private final SettingsService settings;
    private final ActivityLogService log;
    private final ObjectMapper json;

    public CmsService(MediaAssetRepository mediaRepo, TestimonialRepository testimonialRepo,
                      FaqItemRepository faqRepo, AnnouncementRepository announcementRepo,
                      CmsPageBlockRepository blockRepo, FileStorageService storage,
                      SettingsService settings, ActivityLogService log, ObjectMapper json) {
        this.mediaRepo = mediaRepo; this.testimonialRepo = testimonialRepo;
        this.faqRepo = faqRepo; this.announcementRepo = announcementRepo;
        this.blockRepo = blockRepo; this.storage = storage;
        this.settings = settings; this.log = log; this.json = json;
    }

    // ---- Media Library ----

    @Transactional(readOnly = true)
    public List<MediaAssetView> listMedia(String sectionTag) {
        List<MediaAsset> list = (sectionTag == null || sectionTag.isBlank())
                ? mediaRepo.findAllByOrderByCreatedAtDesc()
                : mediaRepo.findBySectionTagOrderByCreatedAtDesc(sectionTag.trim());
        return list.stream().map(this::toMediaView).toList();
    }

    @Transactional
    public MediaAssetView uploadMedia(MultipartFile file, String altText, String description, String sectionTag, String actor) {
        FileStorageService.StoredFile sf = storage.storeMedia(file);
        MediaAsset m = new MediaAsset();
        m.setStoredName(sf.storedName());
        m.setOriginalName(sf.originalName());
        m.setContentType(sf.contentType());
        m.setSizeBytes(sf.size());
        m.setAltText(blankToNull(altText));
        m.setDescription(blankToNull(description));
        m.setSectionTag(blankToNull(sectionTag));
        m.setUploadedBy(actor);
        m = mediaRepo.saveAndFlush(m);
        log.log(actor, "CMS_MEDIA_UPLOADED", "MediaAsset", m.getId(), m.getOriginalName());
        return toMediaView(m);
    }

    @Transactional
    public MediaAssetView updateMediaMeta(Long id, MediaMetaRequest r, String actor) {
        MediaAsset m = mediaRepo.findById(id).orElseThrow(() -> new NotFoundException("Media asset not found."));
        m.setAltText(blankToNull(r.altText()));
        m.setDescription(blankToNull(r.description()));
        m.setSectionTag(blankToNull(r.sectionTag()));
        m = mediaRepo.save(m);
        log.log(actor, "CMS_MEDIA_UPDATED", "MediaAsset", m.getId(), m.getOriginalName());
        return toMediaView(m);
    }

    @Transactional
    public MediaAssetView replaceMediaFile(Long id, MultipartFile file, String actor) {
        MediaAsset m = mediaRepo.findById(id).orElseThrow(() -> new NotFoundException("Media asset not found."));
        String old = m.getStoredName();
        FileStorageService.StoredFile sf = storage.storeMedia(file);
        m.setStoredName(sf.storedName());
        m.setOriginalName(sf.originalName());
        m.setContentType(sf.contentType());
        m.setSizeBytes(sf.size());
        m = mediaRepo.saveAndFlush(m);
        storage.delete(FileStorageService.MEDIA, old);
        log.log(actor, "CMS_MEDIA_REPLACED", "MediaAsset", m.getId(), m.getOriginalName());
        return toMediaView(m);
    }

    @Transactional
    public void deleteMedia(Long id, String actor) {
        MediaAsset m = mediaRepo.findById(id).orElseThrow(() -> new NotFoundException("Media asset not found."));
        String stored = m.getStoredName();
        mediaRepo.delete(m);
        storage.delete(FileStorageService.MEDIA, stored);
        log.log(actor, "CMS_MEDIA_DELETED", "MediaAsset", id, m.getOriginalName());
    }

    @Transactional(readOnly = true)
    public MediaFileResult loadMedia(Long id) {
        MediaAsset m = mediaRepo.findById(id).orElseThrow(() -> new NotFoundException("Media asset not found."));
        Resource res = storage.load(FileStorageService.MEDIA, m.getStoredName());
        return new MediaFileResult(res, m.getContentType());
    }

    public record MediaFileResult(Resource resource, String contentType) {}

    // ---- Testimonials ----

    @Transactional(readOnly = true)
    public List<TestimonialView> listTestimonials(boolean publishedOnly) {
        List<Testimonial> list = publishedOnly
                ? testimonialRepo.findByPublishedTrueOrderBySortOrderAscIdDesc()
                : testimonialRepo.findAllByOrderBySortOrderAscIdDesc();
        return list.stream().map(this::toTestimonialView).toList();
    }

    @Transactional
    public TestimonialView saveTestimonial(Long id, TestimonialRequest r, MultipartFile photo, String actor) {
        Testimonial t = id == null ? new Testimonial()
                : testimonialRepo.findById(id).orElseThrow(() -> new NotFoundException("Testimonial not found."));
        t.setAuthorName(r.authorName().trim());
        t.setRoleOrCompany(blankToNull(r.roleOrCompany()));
        t.setProjectOrPlace(blankToNull(r.projectOrPlace()));
        t.setQuote(r.quote().trim());
        t.setRating(Math.max(1, Math.min(5, r.rating())));
        t.setPublished(r.published());
        t.setSortOrder(r.sortOrder());
        if (photo != null && !photo.isEmpty()) {
            String old = t.getPhotoName();
            t.setPhotoName(storage.storeMedia(photo).storedName());
            if (old != null) storage.delete(FileStorageService.MEDIA, old);
        }
        t = testimonialRepo.save(t);
        log.log(actor, id == null ? "CMS_TESTIMONIAL_CREATED" : "CMS_TESTIMONIAL_UPDATED", "Testimonial", t.getId(), t.getAuthorName());
        return toTestimonialView(t);
    }

    @Transactional
    public void deleteTestimonial(Long id, String actor) {
        Testimonial t = testimonialRepo.findById(id).orElseThrow(() -> new NotFoundException("Testimonial not found."));
        String old = t.getPhotoName();
        testimonialRepo.delete(t);
        if (old != null) storage.delete(FileStorageService.MEDIA, old);
        log.log(actor, "CMS_TESTIMONIAL_DELETED", "Testimonial", id, t.getAuthorName());
    }

    @Transactional(readOnly = true)
    public MediaFileResult loadTestimonialPhoto(Long id) {
        Testimonial t = testimonialRepo.findById(id).orElseThrow(() -> new NotFoundException("Testimonial not found."));
        if (t.getPhotoName() == null) throw new NotFoundException("No photo.");
        return new MediaFileResult(storage.load(FileStorageService.MEDIA, t.getPhotoName()), storage.contentTypeFor(t.getPhotoName()));
    }

    // ---- FAQs ----

    @Transactional(readOnly = true)
    public List<FaqView> listFaqs(boolean publishedOnly) {
        List<FaqItem> list = publishedOnly
                ? faqRepo.findByPublishedTrueOrderBySortOrderAscIdDesc()
                : faqRepo.findAllByOrderBySortOrderAscIdDesc();
        return list.stream().map(f -> new FaqView(f.getId(), f.getQuestion(), f.getAnswer(), f.getCategory(), f.isPublished(), f.getSortOrder(), f.getCreatedAt())).toList();
    }

    @Transactional
    public FaqView saveFaq(Long id, FaqRequest r, String actor) {
        FaqItem f = id == null ? new FaqItem()
                : faqRepo.findById(id).orElseThrow(() -> new NotFoundException("FAQ not found."));
        f.setQuestion(r.question().trim());
        f.setAnswer(r.answer().trim());
        f.setCategory(blankToNull(r.category()));
        f.setPublished(r.published());
        f.setSortOrder(r.sortOrder());
        f = faqRepo.save(f);
        log.log(actor, id == null ? "CMS_FAQ_CREATED" : "CMS_FAQ_UPDATED", "FaqItem", f.getId(), f.getQuestion());
        return new FaqView(f.getId(), f.getQuestion(), f.getAnswer(), f.getCategory(), f.isPublished(), f.getSortOrder(), f.getCreatedAt());
    }

    @Transactional
    public void deleteFaq(Long id, String actor) {
        FaqItem f = faqRepo.findById(id).orElseThrow(() -> new NotFoundException("FAQ not found."));
        faqRepo.delete(f);
        log.log(actor, "CMS_FAQ_DELETED", "FaqItem", id, f.getQuestion());
    }

    // ---- Announcements ----

    @Transactional(readOnly = true)
    public List<AnnouncementView> listAnnouncements(boolean activeOnly) {
        LocalDate today = LocalDate.now();
        List<Announcement> list = activeOnly
                ? announcementRepo.findByActiveTrueOrderByCreatedAtDesc().stream()
                    .filter(a -> (a.getStartDate() == null || !today.isBefore(a.getStartDate()))
                            && (a.getEndDate() == null || !today.isAfter(a.getEndDate())))
                    .toList()
                : announcementRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(a -> new AnnouncementView(a.getId(), a.getTitle(), a.getMessage(), a.getLinkText(), a.getLinkUrl(), a.isActive(), a.getStartDate(), a.getEndDate(), a.getCreatedAt())).toList();
    }

    @Transactional
    public AnnouncementView saveAnnouncement(Long id, AnnouncementRequest r, String actor) {
        Announcement a = id == null ? new Announcement()
                : announcementRepo.findById(id).orElseThrow(() -> new NotFoundException("Announcement not found."));
        a.setTitle(r.title().trim());
        a.setMessage(r.message().trim());
        a.setLinkText(blankToNull(r.linkText()));
        a.setLinkUrl(blankToNull(r.linkUrl()));
        a.setActive(r.active());
        a.setStartDate(r.startDate());
        a.setEndDate(r.endDate());
        a = announcementRepo.save(a);
        log.log(actor, id == null ? "CMS_ANNOUNCEMENT_CREATED" : "CMS_ANNOUNCEMENT_UPDATED", "Announcement", a.getId(), a.getTitle());
        return new AnnouncementView(a.getId(), a.getTitle(), a.getMessage(), a.getLinkText(), a.getLinkUrl(), a.isActive(), a.getStartDate(), a.getEndDate(), a.getCreatedAt());
    }

    @Transactional
    public void deleteAnnouncement(Long id, String actor) {
        Announcement a = announcementRepo.findById(id).orElseThrow(() -> new NotFoundException("Announcement not found."));
        announcementRepo.delete(a);
        log.log(actor, "CMS_ANNOUNCEMENT_DELETED", "Announcement", id, a.getTitle());
    }

    // ---- Page Blocks (Homepage & About Us with Draft / Publish / Preview) ----

    @Transactional(readOnly = true)
    public CmsBlockView getBlock(String key) {
        String k = normalizeKey(key);
        CmsPageBlock b = blockRepo.findByBlockKey(k).orElse(null);
        Map<String, Object> def = defaultBlock(k);
        Map<String, Object> pub = (b != null && b.getPublishedJson() != null) ? merge(def, parseJson(b.getPublishedJson())) : def;
        Map<String, Object> draft = (b != null && b.getDraftJson() != null) ? merge(def, parseJson(b.getDraftJson())) : pub;
        boolean dirty = b != null && b.getDraftJson() != null && !Objects.equals(b.getDraftJson(), b.getPublishedJson());
        return new CmsBlockView(k, draft, pub, dirty, b == null ? null : b.getUpdatedBy(), b == null ? null : b.getPublishedAt());
    }

    @Transactional
    public CmsBlockView saveDraft(String key, Map<String, Object> content, String actor) {
        String k = normalizeKey(key);
        CmsPageBlock b = blockRepo.findByBlockKey(k).orElseGet(() -> {
            CmsPageBlock nb = new CmsPageBlock();
            nb.setBlockKey(k);
            return nb;
        });
        b.setDraftJson(toJson(content));
        b.setUpdatedBy(actor);
        blockRepo.save(b);
        log.log(actor, "CMS_DRAFT_SAVED", "CmsPageBlock", b.getId(), k);
        return getBlock(k);
    }

    @Transactional
    public CmsBlockView publish(String key, String actor) {
        String k = normalizeKey(key);
        CmsPageBlock b = blockRepo.findByBlockKey(k).orElseGet(() -> {
            CmsPageBlock nb = new CmsPageBlock();
            nb.setBlockKey(k);
            nb.setDraftJson(toJson(defaultBlock(k)));
            return nb;
        });
        if (b.getDraftJson() == null) b.setDraftJson(toJson(defaultBlock(k)));
        b.setPublishedJson(b.getDraftJson());
        b.setPublishedAt(LocalDateTime.now());
        b.setUpdatedBy(actor);
        blockRepo.save(b);
        log.log(actor, "CMS_PUBLISHED", "CmsPageBlock", b.getId(), k);
        return getBlock(k);
    }

    @Transactional
    public CmsBlockView discardDraft(String key, String actor) {
        String k = normalizeKey(key);
        CmsPageBlock b = blockRepo.findByBlockKey(k).orElse(null);
        if (b != null) {
            b.setDraftJson(b.getPublishedJson());
            b.setUpdatedBy(actor);
            blockRepo.save(b);
            log.log(actor, "CMS_DRAFT_DISCARDED", "CmsPageBlock", b.getId(), k);
        }
        return getBlock(k);
    }

    @Transactional(readOnly = true)
    public PublicCmsPayload publicPayload(boolean preview) {
        CmsBlockView hp = getBlock("homepage");
        CmsBlockView ab = getBlock("about");
        return new PublicCmsPayload(
                settings.all(),
                preview ? hp.draft() : hp.published(),
                preview ? ab.draft() : ab.published(),
                listTestimonials(!preview),
                listFaqs(!preview),
                listAnnouncements(!preview),
                preview
        );
    }

    // ---- Defaults & Helpers ----

    private Map<String, Object> defaultBlock(String key) {
        Map<String, Object> m = new LinkedHashMap<>();
        if ("homepage".equals(key)) {
            m.put("heroEyebrow", "ISO-Grade Fabrication & Industrial Engineering · Pune");
            m.put("heroTitle", "Precision Steel Fabrication & Turnkey Engineering");
            m.put("heroSubtitle", "Heavy structural steelwork, CNC laser cutting, TIG/MIG welding, and turnkey industrial solutions delivered on schedule by Chitrangan Enterprises.");
            m.put("heroImage", "/images/hero.jpg");
            m.put("primaryBtnText", "Request a Quotation");
            m.put("primaryBtnUrl", "/quote.html");
            m.put("secondaryBtnText", "Explore Services");
            m.put("secondaryBtnUrl", "/services.html");
            m.put("promoEnabled", false);
            m.put("promoText", "Now booking Q2 industrial shed fabrication & CNC machining slots across Pune MIDC.");
            m.put("promoLinkText", "Get a Quote");
            m.put("promoLinkUrl", "/quote.html");
            m.put("stat1Value", "14+");
            m.put("stat1Label", "Years in Engineering");
            m.put("stat2Value", "450+");
            m.put("stat2Label", "Industrial Projects");
            m.put("stat3Value", "98%");
            m.put("stat3Label", "On-Time Delivery");
            m.put("stat4Value", "24/7");
            m.put("stat4Label", "Client Portal Tracking");
            m.put("showServices", true);
            m.put("showProjects", true);
            m.put("showTestimonials", true);
            m.put("showFaqs", true);
            m.put("showCta", true);
            m.put("sectionOrder", "services,projects,testimonials,faqs,cta");
        } else if ("about".equals(key)) {
            m.put("intro", "Chitrangan Enterprises is a premier industrial fabrication and engineering firm based in Pune, delivering precision structural steel, CNC machining, custom metalwork, and turnkey plant solutions since 2012.");
            m.put("history", "Founded in 2012 in Pune, Chitrangan Enterprises began as a specialized steel fabrication workshop and expanded into full-spectrum industrial fabrication, structural erection, architectural metalwork, and civil-mechanical contracting.");
            m.put("mission", "To engineer durable, high-precision fabrication and industrial structures with transparent itemised pricing, uncompromised weld quality, and reliable delivery timelines.");
            m.put("vision", "To be Maharashtra's most trusted single-roof engineering and metal fabrication partner for industrial, commercial, and architectural projects.");
            m.put("achievements", "450+ completed industrial & commercial projects · Trusted vendor for MIDC manufacturing units · Zero-defect structural inspection record");
            m.put("certifications", "ISO 9001:2015 Quality Management Practices · AWS-Aligned Welding Standards · Industrial Safety & Load Compliance");
            m.put("infrastructure", "Equipped with heavy-duty CNC laser cutting tables, hydraulic press brakes, MIG/TIG/Arc welding bays, overhead gantry cranes, and in-house surface finishing.");
            m.put("teamIntro", "Led by seasoned fabrication engineers, certified welders, CAD detailers, and site supervisors dedicated to craftsmanship.");
            m.put("companyImage", "/images/about.jpg");
        }
        return m;
    }

    private static String normalizeKey(String key) {
        if (key == null) throw new BadRequestException("Invalid CMS block key.");
        String k = key.trim().toLowerCase();
        if (!k.equals("homepage") && !k.equals("about")) throw new BadRequestException("Unsupported CMS block: " + key);
        return k;
    }

    private MediaAssetView toMediaView(MediaAsset m) {
        return new MediaAssetView(m.getId(), "/api/public/media/" + m.getId(), m.getOriginalName(), m.getContentType(),
                m.getSizeBytes(), m.getAltText(), m.getDescription(), m.getSectionTag(), m.getUploadedBy(), m.getCreatedAt());
    }

    private TestimonialView toTestimonialView(Testimonial t) {
        String url = t.getPhotoName() == null ? null : "/api/public/testimonials/" + t.getId() + "/photo";
        return new TestimonialView(t.getId(), t.getAuthorName(), t.getRoleOrCompany(), t.getProjectOrPlace(),
                t.getQuote(), t.getRating(), url, t.isPublished(), t.getSortOrder(), t.getCreatedAt());
    }

    private Map<String, Object> parseJson(String s) {
        try { return json.readValue(s, MAP_TYPE); }
        catch (Exception e) { return Map.of(); }
    }

    private String toJson(Map<String, Object> map) {
        try { return json.writeValueAsString(map == null ? Map.of() : map); }
        catch (Exception e) { throw new BadRequestException("Invalid CMS content payload."); }
    }

    private static Map<String, Object> merge(Map<String, Object> defaults, Map<String, Object> overrides) {
        Map<String, Object> out = new LinkedHashMap<>(defaults);
        if (overrides != null) out.putAll(overrides);
        return out;
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
