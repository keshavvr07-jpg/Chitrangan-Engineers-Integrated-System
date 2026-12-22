package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Views.GalleryView;
import com.fabrication.entity.GalleryItem;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.GalleryItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class GalleryService {
    private final GalleryItemRepository repo;
    private final FileStorageService storage;
    private final ActivityLogService log;

    public GalleryService(GalleryItemRepository repo, FileStorageService storage, ActivityLogService log) {
        this.repo = repo; this.storage = storage; this.log = log;
    }

    @Transactional(readOnly = true)
    public List<GalleryView> published() { return repo.findByPublishedTrueOrderByFeaturedDescCreatedAtDesc().stream().map(Mapper::gallery).toList(); }

    @Transactional(readOnly = true)
    public List<GalleryView> all() { return repo.findAllByOrderByCreatedAtDesc().stream().map(Mapper::gallery).toList(); }

    @Transactional
    public GalleryView create(String title, String category, String description, boolean published, boolean featured, MultipartFile image, String actor) {
        return create(title, category, description, published, featured, null, null, 0, null, image, null, actor);
    }

    @Transactional
    public GalleryView create(String title, String category, String description, boolean published, boolean featured,
                              String completionStatus, java.time.LocalDate completionDate, Integer sortOrder, String extraImages,
                              MultipartFile image, List<MultipartFile> moreImages, String actor) {
        validate(title, category, description);
        if (image == null || image.isEmpty()) throw new BadRequestException("Choose an image for this project.");
        FileStorageService.StoredFile sf = storage.storeImage(image, FileStorageService.GALLERY);
        GalleryItem g = new GalleryItem();
        fill(g, title, category, description, published, featured);
        g.setCompletionStatus(completionStatus == null || completionStatus.isBlank() ? "Completed" : completionStatus.trim());
        g.setCompletionDate(completionDate);
        g.setSortOrder(sortOrder == null ? 0 : sortOrder);
        g.setExtraImages(mergeExtraImages(extraImages, moreImages));
        g.setImageName(sf.storedName());
        try {
            g = repo.saveAndFlush(g);
        } catch (RuntimeException ex) {
            storage.delete(FileStorageService.GALLERY, sf.storedName());
            throw ex;
        }
        log.log(actor, "GALLERY_CREATED", "GalleryItem", g.getId(), g.getTitle());
        return Mapper.gallery(g);
    }

    @Transactional
    public GalleryView update(Long id, String title, String category, String description, boolean published, boolean featured, MultipartFile image, String actor) {
        return update(id, title, category, description, published, featured, null, null, null, null, image, null, actor);
    }

    @Transactional
    public GalleryView update(Long id, String title, String category, String description, boolean published, boolean featured,
                              String completionStatus, java.time.LocalDate completionDate, Integer sortOrder, String extraImages,
                              MultipartFile image, List<MultipartFile> moreImages, String actor) {
        validate(title, category, description);
        GalleryItem g = repo.findById(id).orElseThrow(() -> new NotFoundException("Gallery item not found."));
        String oldImage = g.getImageName();
        if (image != null && !image.isEmpty()) g.setImageName(storage.storeImage(image, FileStorageService.GALLERY).storedName());
        fill(g, title, category, description, published, featured);
        if (completionStatus != null) g.setCompletionStatus(completionStatus.isBlank() ? null : completionStatus.trim());
        if (completionDate != null) g.setCompletionDate(completionDate);
        if (sortOrder != null) g.setSortOrder(sortOrder);
        if (extraImages != null || (moreImages != null && !moreImages.isEmpty())) {
            String base = extraImages != null ? extraImages : g.getExtraImages();
            g.setExtraImages(mergeExtraImages(base, moreImages));
        }
        g = repo.saveAndFlush(g);
        if (image != null && !image.isEmpty()) storage.delete(FileStorageService.GALLERY, oldImage);
        log.log(actor, "GALLERY_UPDATED", "GalleryItem", g.getId(), g.getTitle());
        return Mapper.gallery(g);
    }

    private String mergeExtraImages(String existing, List<MultipartFile> more) {
        java.util.List<String> urls = new java.util.ArrayList<>();
        if (existing != null && !existing.isBlank()) {
            for (String s : existing.split(",")) {
                if (!s.trim().isEmpty()) urls.add(s.trim());
            }
        }
        if (more != null) {
            for (MultipartFile mf : more) {
                if (mf != null && !mf.isEmpty()) {
                    FileStorageService.StoredFile sf = storage.storeImage(mf, FileStorageService.GALLERY);
                    urls.add("/media/gallery/" + sf.storedName());
                }
            }
        }
        return urls.isEmpty() ? null : String.join(",", urls);
    }

    @Transactional
    public void delete(Long id, String actor) {
        GalleryItem g = repo.findById(id).orElseThrow(() -> new NotFoundException("Gallery item not found."));
        repo.delete(g);
        storage.delete(FileStorageService.GALLERY, g.getImageName());
        log.log(actor, "GALLERY_DELETED", "GalleryItem", id, g.getTitle());
    }

    private void fill(GalleryItem g, String title, String category, String description, boolean published, boolean featured) {
        g.setTitle(title.trim());
        g.setCategory(category.trim());
        g.setDescription(description == null || description.isBlank() ? null : description.trim());
        g.setPublished(published);
        g.setFeatured(featured);
    }

    private void validate(String title, String category, String description) {
        if (title == null || title.isBlank() || title.length() > 150) throw new BadRequestException("Enter a title (up to 150 characters).");
        if (category == null || category.isBlank() || category.length() > 100) throw new BadRequestException("Enter a category (up to 100 characters).");
        if (description != null && description.length() > 2000) throw new BadRequestException("The description is too long (2000 characters maximum).");
    }
}
