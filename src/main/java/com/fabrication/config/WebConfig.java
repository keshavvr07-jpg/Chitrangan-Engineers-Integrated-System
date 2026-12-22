package com.fabrication.config;

import com.fabrication.service.FileStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Publishes only uploads/gallery at /media/gallery/**. Customer attachments are never served directly. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final FileStorageService storage;

    public WebConfig(FileStorageService storage) { this.storage = storage; }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = storage.dir(FileStorageService.GALLERY).toUri().toString();
        if (!location.endsWith("/")) location += "/";
        registry.addResourceHandler("/media/gallery/**").addResourceLocations(location);
    }
}
