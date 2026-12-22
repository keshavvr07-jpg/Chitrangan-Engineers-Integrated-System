package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "services")
public class ServiceItem extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "category_id") private ServiceCategory category;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, unique = true, length = 160) private String slug;
    @Column(length = 2000) private String description;
    @Column(nullable = false, length = 20) private String pricingModel = "QUOTATION";
    @Column(nullable = false) private int sortOrder;
    @Column(nullable = false) private boolean active = true;
    @Column(length = 250) private String imageUrl;
    private Boolean featured;

    public ServiceCategory getCategory() { return category; } public void setCategory(ServiceCategory v) { category = v; }
    public String getName() { return name; } public void setName(String v) { name = v; }
    public String getSlug() { return slug; } public void setSlug(String v) { slug = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public String getPricingModel() { return pricingModel; }
    public int getSortOrder() { return sortOrder; } public void setSortOrder(int v) { sortOrder = v; }
    public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
    public String getImageUrl() { return imageUrl; } public void setImageUrl(String v) { imageUrl = v; }
    public boolean isFeatured() { return Boolean.TRUE.equals(featured); } public void setFeatured(boolean v) { featured = v; }
}
