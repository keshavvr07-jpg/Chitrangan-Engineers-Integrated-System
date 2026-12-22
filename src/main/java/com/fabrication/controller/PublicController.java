package com.fabrication.controller;

import com.fabrication.dto.CmsDtos.PublicCmsPayload;
import com.fabrication.dto.Requests.ContactRequest;
import com.fabrication.dto.Views.CategoryView;
import com.fabrication.dto.Views.GalleryView;
import com.fabrication.dto.Views.ServiceView;
import com.fabrication.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Public read-only endpoints + contact submission + visitor tracking + CMS media delivery. */
@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final SettingsService settings;
    private final CatalogService catalog;
    private final GalleryService gallery;
    private final ContactService contact;
    private final CmsService cms;
    private final AnalyticsService analytics;

    public PublicController(SettingsService settings, CatalogService catalog, GalleryService gallery,
                            ContactService contact, CmsService cms, AnalyticsService analytics) {
        this.settings = settings; this.catalog = catalog; this.gallery = gallery;
        this.contact = contact; this.cms = cms; this.analytics = analytics;
    }

    @GetMapping("/settings") public Map<String, String> settings() { return settings.all(); }
    @GetMapping("/catalog") public List<CategoryView> catalog() { return catalog.publicCatalog(); }
    @GetMapping("/services/{slug}") public ServiceView service(@PathVariable String slug) { return catalog.publicService(slug); }
    @GetMapping("/gallery") public List<GalleryView> gallery() { return gallery.published(); }

    /** Dynamic CMS payload for public website; preview=true is honored only for signed-in ADMIN users. */
    @GetMapping("/cms")
    public PublicCmsPayload cms(@RequestParam(defaultValue = "false") boolean preview, Authentication auth) {
        boolean isAdmin = auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return cms.publicPayload(preview && isAdmin);
    }

    @GetMapping("/media/{id}")
    public ResponseEntity<Resource> media(@PathVariable Long id) {
        CmsService.MediaFileResult f = cms.loadMedia(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .body(f.resource());
    }

    @GetMapping("/testimonials/{id}/photo")
    public ResponseEntity<Resource> testimonialPhoto(@PathVariable Long id) {
        CmsService.MediaFileResult f = cms.loadTestimonialPhoto(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .body(f.resource());
    }

    /** Lightweight visit tracker for real database-driven visitor statistics. */
    @PostMapping("/visit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void visit(@RequestBody(required = false) Map<String, String> body, HttpServletRequest req) {
        String path = (body != null && body.get("path") != null) ? body.get("path") : "/";
        String raw = (req.getRemoteAddr() == null ? "0.0.0.0" : req.getRemoteAddr()) + "|" + (req.getHeader("User-Agent") == null ? "" : req.getHeader("User-Agent"));
        analytics.recordVisit(path, sha256Short(raw));
    }

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> contact(@Valid @RequestBody ContactRequest r) {
        contact.submit(r);
        return Map.of("message", "Thank you. We have received your message and will get back to you.");
    }

    private static String sha256Short(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d).substring(0, 32);
        } catch (Exception e) { return "anon"; }
    }
}
