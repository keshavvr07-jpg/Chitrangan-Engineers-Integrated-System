package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.CategoryRequest;
import com.fabrication.dto.Requests.ServiceRequest;
import com.fabrication.dto.Views.CategoryView;
import com.fabrication.dto.Views.ServiceView;
import com.fabrication.entity.ServiceCategory;
import com.fabrication.entity.ServiceItem;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.EnquiryRepository;
import com.fabrication.repository.ServiceCategoryRepository;
import com.fabrication.repository.ServiceItemRepository;
import com.fabrication.util.Slugs;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CatalogService {
    private final ServiceCategoryRepository categories;
    private final ServiceItemRepository services;
    private final EnquiryRepository enquiries;
    private final ActivityLogService log;

    public CatalogService(ServiceCategoryRepository categories, ServiceItemRepository services, EnquiryRepository enquiries, ActivityLogService log) {
        this.categories = categories; this.services = services; this.enquiries = enquiries; this.log = log;
    }

    /** Only active categories with their active services: this is what the public site and new enquiries can use. */
    @Transactional(readOnly = true)
    public List<CategoryView> publicCatalog() {
        return build(categories.findByActiveTrueOrderBySortOrderAscNameAsc(), services.findByActiveTrueOrderBySortOrderAscNameAsc());
    }

    @Transactional(readOnly = true)
    public List<CategoryView> adminCatalog() {
        return build(categories.findAllByOrderBySortOrderAscNameAsc(), services.findAllByOrderBySortOrderAscNameAsc());
    }

    private List<CategoryView> build(List<ServiceCategory> cats, List<ServiceItem> items) {
        Map<Long, List<ServiceView>> byCategory = new HashMap<>();
        for (ServiceItem s : items) byCategory.computeIfAbsent(s.getCategory().getId(), k -> new ArrayList<>()).add(Mapper.service(s));
        return cats.stream().map(c -> Mapper.category(c, byCategory.getOrDefault(c.getId(), List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public ServiceView publicService(String slug) {
        ServiceItem s = services.findBySlug(slug).orElseThrow(() -> new NotFoundException("Service not found."));
        if (!s.isActive() || !s.getCategory().isActive()) throw new NotFoundException("Service not found.");
        return Mapper.service(s);
    }

    @Transactional
    public CategoryView saveCategory(Long id, CategoryRequest r, String actor) {
        ServiceCategory c;
        if (id == null) {
            c = new ServiceCategory();
            c.setSlug(uniqueSlug(Slugs.of(r.name()), true));
        } else {
            c = categories.findById(id).orElseThrow(() -> new NotFoundException("Category not found."));
        }
        c.setName(r.name().trim());
        c.setDescription(blankToNull(r.description()));
        c.setIcon(blankToNull(r.icon()));
        c.setSortOrder(r.sortOrder());
        c.setActive(r.active());
        c = categories.save(c);
        log.log(actor, id == null ? "CATEGORY_CREATED" : "CATEGORY_UPDATED", "ServiceCategory", c.getId(), c.getName());
        return Mapper.category(c, List.of());
    }

    @Transactional
    public ServiceView saveService(Long id, ServiceRequest r, String actor) {
        ServiceCategory cat = categories.findById(r.categoryId()).orElseThrow(() -> new NotFoundException("Category not found."));
        ServiceItem s;
        if (id == null) {
            s = new ServiceItem();
            s.setSlug(uniqueSlug(Slugs.of(r.name()), false));
        } else {
            s = services.findById(id).orElseThrow(() -> new NotFoundException("Service not found."));
        }
        s.setCategory(cat);
        s.setName(r.name().trim());
        s.setDescription(blankToNull(r.description()));
        s.setSortOrder(r.sortOrder());
        s.setActive(r.active());
        if (r.imageUrl() != null) s.setImageUrl(blankToNull(r.imageUrl()));
        if (r.featured() != null) s.setFeatured(r.featured());
        s = services.save(s);
        log.log(actor, id == null ? "SERVICE_CREATED" : "SERVICE_UPDATED", "Service", s.getId(), s.getName() + (s.isActive() ? " (active)" : " (inactive)"));
        return Mapper.service(s);
    }

    @Transactional
    public ServiceView setActive(Long id, boolean active, String actor) {
        ServiceItem s = services.findById(id).orElseThrow(() -> new NotFoundException("Service not found."));
        s.setActive(active);
        log.log(actor, active ? "SERVICE_ACTIVATED" : "SERVICE_DEACTIVATED", "Service", s.getId(), s.getName());
        return Mapper.service(s);
    }

    @Transactional
    public void deleteService(Long id, String actor) {
        ServiceItem s = services.findById(id).orElseThrow(() -> new NotFoundException("Service not found."));
        if (enquiries.existsByServicesId(id)) throw new ConflictException("This service is used in existing enquiries. Deactivate it instead of deleting it.");
        services.delete(s);
        log.log(actor, "SERVICE_DELETED", "Service", id, s.getName());
    }

    private String uniqueSlug(String base, boolean category) {
        String slug = base;
        int n = 2;
        while (category ? categories.existsBySlug(slug) : services.existsBySlug(slug)) slug = base + "-" + n++;
        return slug;
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
