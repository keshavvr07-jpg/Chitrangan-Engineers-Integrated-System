package com.fabrication.controller;

import com.fabrication.dto.CmsDtos.*;
import com.fabrication.service.CmsService;
import com.fabrication.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/** Admin-only Website Content Management System (CMS) endpoints. */
@RestController
@RequestMapping("/api/admin/cms")
public class AdminCmsController {
    private final CmsService cms;
    private final SettingsService settings;

    public AdminCmsController(CmsService cms, SettingsService settings) {
        this.cms = cms; this.settings = settings;
    }

    // ---- Media Library ----

    @GetMapping("/media")
    public List<MediaAssetView> listMedia(@RequestParam(required = false) String sectionTag) {
        return cms.listMedia(sectionTag);
    }

    @PostMapping(path = "/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MediaAssetView uploadMedia(Principal p,
                                      @RequestPart("file") MultipartFile file,
                                      @RequestParam(required = false) String altText,
                                      @RequestParam(required = false) String description,
                                      @RequestParam(required = false) String sectionTag) {
        return cms.uploadMedia(file, altText, description, sectionTag, p.getName());
    }

    @PutMapping("/media/{id}")
    public MediaAssetView updateMediaMeta(Principal p, @PathVariable Long id, @Valid @RequestBody MediaMetaRequest r) {
        return cms.updateMediaMeta(id, r, p.getName());
    }

    @PostMapping(path = "/media/{id}/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MediaAssetView replaceMediaFile(Principal p, @PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return cms.replaceMediaFile(id, file, p.getName());
    }

    @DeleteMapping("/media/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedia(Principal p, @PathVariable Long id) {
        cms.deleteMedia(id, p.getName());
    }

    // ---- Company Logo Upload / Remove ----

    @PostMapping(path = "/company-logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> uploadLogo(Principal p, @RequestPart("file") MultipartFile file) {
        MediaAssetView m = cms.uploadMedia(file, "Company Logo", "Chitrangan Enterprises Logo", "logo", p.getName());
        return settings.update(Map.of("company.logoUrl", m.url()), p.getName());
    }

    @DeleteMapping("/company-logo")
    public Map<String, String> removeLogo(Principal p) {
        return settings.update(Map.of("company.logoUrl", ""), p.getName());
    }

    // ---- Page Blocks (homepage, about) with Draft / Publish / Discard ----

    @GetMapping("/blocks/{key}")
    public CmsBlockView getBlock(@PathVariable String key) {
        return cms.getBlock(key);
    }

    @PutMapping("/blocks/{key}")
    public CmsBlockView saveDraft(Principal p, @PathVariable String key, @RequestBody Map<String, Object> body) {
        return cms.saveDraft(key, body, p.getName());
    }

    @PostMapping("/blocks/{key}/publish")
    public CmsBlockView publish(Principal p, @PathVariable String key) {
        return cms.publish(key, p.getName());
    }

    @PostMapping("/blocks/{key}/discard")
    public CmsBlockView discard(Principal p, @PathVariable String key) {
        return cms.discardDraft(key, p.getName());
    }

    // ---- Testimonials ----

    @GetMapping("/testimonials")
    public List<TestimonialView> listTestimonials() { return cms.listTestimonials(false); }

    @PostMapping(path = "/testimonials", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TestimonialView createTestimonialJson(Principal p, @Valid @RequestBody TestimonialRequest r) {
        return cms.saveTestimonial(null, r, null, p.getName());
    }

    @PostMapping(path = "/testimonials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TestimonialView createTestimonialMultipart(Principal p,
                                                      @Valid @RequestPart("data") TestimonialRequest r,
                                                      @RequestPart(value = "photo", required = false) MultipartFile photo) {
        return cms.saveTestimonial(null, r, photo, p.getName());
    }

    @PutMapping(path = "/testimonials/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public TestimonialView updateTestimonialJson(Principal p, @PathVariable Long id, @Valid @RequestBody TestimonialRequest r) {
        return cms.saveTestimonial(id, r, null, p.getName());
    }

    @PutMapping(path = "/testimonials/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TestimonialView updateTestimonialMultipart(Principal p, @PathVariable Long id,
                                                      @Valid @RequestPart("data") TestimonialRequest r,
                                                      @RequestPart(value = "photo", required = false) MultipartFile photo) {
        return cms.saveTestimonial(id, r, photo, p.getName());
    }

    @DeleteMapping("/testimonials/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTestimonial(Principal p, @PathVariable Long id) {
        cms.deleteTestimonial(id, p.getName());
    }

    // ---- FAQs ----

    @GetMapping("/faqs")
    public List<FaqView> listFaqs() { return cms.listFaqs(false); }

    @PostMapping("/faqs")
    @ResponseStatus(HttpStatus.CREATED)
    public FaqView createFaq(Principal p, @Valid @RequestBody FaqRequest r) {
        return cms.saveFaq(null, r, p.getName());
    }

    @PutMapping("/faqs/{id}")
    public FaqView updateFaq(Principal p, @PathVariable Long id, @Valid @RequestBody FaqRequest r) {
        return cms.saveFaq(id, r, p.getName());
    }

    @DeleteMapping("/faqs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFaq(Principal p, @PathVariable Long id) {
        cms.deleteFaq(id, p.getName());
    }

    // ---- Announcements ----

    @GetMapping("/announcements")
    public List<AnnouncementView> listAnnouncements() { return cms.listAnnouncements(false); }

    @PostMapping("/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementView createAnnouncement(Principal p, @Valid @RequestBody AnnouncementRequest r) {
        return cms.saveAnnouncement(null, r, p.getName());
    }

    @PutMapping("/announcements/{id}")
    public AnnouncementView updateAnnouncement(Principal p, @PathVariable Long id, @Valid @RequestBody AnnouncementRequest r) {
        return cms.saveAnnouncement(id, r, p.getName());
    }

    @DeleteMapping("/announcements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnnouncement(Principal p, @PathVariable Long id) {
        cms.deleteAnnouncement(id, p.getName());
    }
}
