package com.fabrication.controller;

import com.fabrication.dto.Requests.*;
import com.fabrication.dto.Views.*;
import com.fabrication.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/** Admin management screens: dashboard, customers, service catalogue, gallery, messages, settings and activity log. */
@RestController
@RequestMapping("/api/admin")
public class AdminManageController {
    private final DashboardService dashboard;
    private final AccountService accounts;
    private final CatalogService catalog;
    private final GalleryService gallery;
    private final ContactService contact;
    private final SettingsService settings;
    private final ActivityLogService activity;

    public AdminManageController(DashboardService dashboard, AccountService accounts, CatalogService catalog, GalleryService gallery,
                                 ContactService contact, SettingsService settings, ActivityLogService activity) {
        this.dashboard = dashboard; this.accounts = accounts; this.catalog = catalog; this.gallery = gallery;
        this.contact = contact; this.settings = settings; this.activity = activity;
    }

    @GetMapping("/dashboard") public AdminDashboard dashboard() { return dashboard.admin(); }

    // ---- customers ----
    @GetMapping("/customers")
    public PageResponse<UserView> customers(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return accounts.customers(q, page, size);
    }

    @GetMapping("/customers/{id}") public UserView customer(@PathVariable Long id) { return accounts.customer(id); }

    @PutMapping("/customers/{id}")
    public UserView updateCustomer(Principal p, @PathVariable Long id, @Valid @RequestBody CustomerUpdateRequest r) { return accounts.updateCustomer(id, r, p.getName()); }

    @DeleteMapping("/customers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomer(Principal p, @PathVariable Long id) { accounts.deleteCustomer(id, p.getName()); }

    @PostMapping(path = "/users/{id}/profile-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserView uploadUserPhoto(Principal p, @PathVariable Long id, @RequestParam("photo") MultipartFile photo) {
        return accounts.uploadUserProfilePhoto(id, photo, p.getName());
    }

    @DeleteMapping("/users/{id}/profile-photo")
    public UserView removeUserPhoto(Principal p, @PathVariable Long id) {
        return accounts.removeUserProfilePhoto(id, p.getName());
    }

    // ---- service catalogue ----
    @GetMapping("/catalog") public List<CategoryView> catalog() { return catalog.adminCatalog(); }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryView createCategory(Principal p, @Valid @RequestBody CategoryRequest r) { return catalog.saveCategory(null, r, p.getName()); }

    @PutMapping("/categories/{id}")
    public CategoryView updateCategory(Principal p, @PathVariable Long id, @Valid @RequestBody CategoryRequest r) { return catalog.saveCategory(id, r, p.getName()); }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceView createService(Principal p, @Valid @RequestBody ServiceRequest r) { return catalog.saveService(null, r, p.getName()); }

    @PutMapping("/services/{id}")
    public ServiceView updateService(Principal p, @PathVariable Long id, @Valid @RequestBody ServiceRequest r) { return catalog.saveService(id, r, p.getName()); }

    @PostMapping("/services/{id}/active")
    public ServiceView setActive(Principal p, @PathVariable Long id, @RequestParam boolean value) { return catalog.setActive(id, value, p.getName()); }

    @DeleteMapping("/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(Principal p, @PathVariable Long id) { catalog.deleteService(id, p.getName()); }

    // ---- gallery ----
    @GetMapping("/gallery") public List<GalleryView> gallery() { return gallery.all(); }

    @PostMapping(path = "/gallery", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GalleryView createGallery(Principal p, @RequestParam String title, @RequestParam String category, @RequestParam(required = false) String description,
                                     @RequestParam(defaultValue = "true") boolean published, @RequestParam(defaultValue = "false") boolean featured,
                                     @RequestParam(required = false) String completionStatus,
                                     @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate completionDate,
                                     @RequestParam(required = false) Integer sortOrder,
                                     @RequestParam(required = false) String extraImages,
                                     @RequestParam(value = "image", required = false) MultipartFile image,
                                     @RequestParam(value = "moreImages", required = false) List<MultipartFile> moreImages) {
        return gallery.create(title, category, description, published, featured, completionStatus, completionDate, sortOrder, extraImages, image, moreImages, p.getName());
    }

    @PutMapping(path = "/gallery/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public GalleryView updateGallery(Principal p, @PathVariable Long id, @RequestParam String title, @RequestParam String category,
                                     @RequestParam(required = false) String description, @RequestParam(defaultValue = "true") boolean published,
                                     @RequestParam(defaultValue = "false") boolean featured,
                                     @RequestParam(required = false) String completionStatus,
                                     @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate completionDate,
                                     @RequestParam(required = false) Integer sortOrder,
                                     @RequestParam(required = false) String extraImages,
                                     @RequestParam(value = "image", required = false) MultipartFile image,
                                     @RequestParam(value = "moreImages", required = false) List<MultipartFile> moreImages) {
        return gallery.update(id, title, category, description, published, featured, completionStatus, completionDate, sortOrder, extraImages, image, moreImages, p.getName());
    }

    @DeleteMapping("/gallery/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGallery(Principal p, @PathVariable Long id) { gallery.delete(id, p.getName()); }

    // ---- contact messages ----
    @GetMapping("/messages") public List<MessageView> messages() { return contact.all(); }

    @PostMapping("/messages/{id}/seen")
    public MessageView seen(@PathVariable Long id, @RequestParam boolean value) { return contact.setSeen(id, value); }

    @DeleteMapping("/messages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(Principal p, @PathVariable Long id) { contact.delete(id, p.getName()); }

    // ---- settings and audit ----
    @GetMapping("/settings") public Map<String, String> settings() { return settings.all(); }

    @PutMapping("/settings")
    public Map<String, String> updateSettings(Principal p, @RequestBody Map<String, String> body) { return settings.update(body, p.getName()); }

    @GetMapping("/activity")
    public PageResponse<ActivityView> activity(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) { return activity.page(page, size); }
}
