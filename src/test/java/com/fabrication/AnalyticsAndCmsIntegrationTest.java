package com.fabrication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AnalyticsAndCmsIntegrationTest extends IntegrationTestBase {

    @Test
    void advancedAnalyticsFiltersExportsVisitorTrackingAndGlobalSearch() throws Exception {
        // 1. Track public website visits
        mvc.perform(post("/api/public/visit").with(csrf())
                        .contentType("application/json")
                        .content("{\"path\":\"/index.html\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/public/visit").with(csrf())
                        .contentType("application/json")
                        .content("{\"path\":\"/projects.html\"}"))
                .andExpect(status().isNoContent());

        // 2. Detailed analytics across ranges (MONTH, TODAY, CUSTOM)
        mvc.perform(get("/api/admin/analytics/detailed?range=MONTH").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.range").value("MONTH"))
                .andExpect(jsonPath("$.websiteVisits.current", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.monthlySeries", hasSize(6)))
                .andExpect(jsonPath("$.quotationStatusCounts").isMap());

        String today = LocalDate.now().toString();
        mvc.perform(get("/api/admin/analytics/detailed?range=CUSTOM&from=" + today + "&to=" + today).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.range").value("CUSTOM"))
                .andExpect(jsonPath("$.fromDate").value(today));

        // 3. Downloadable PDF and Excel/CSV analytics reports
        MvcResult pdfRes = mvc.perform(get("/api/admin/analytics/export/pdf?range=MONTH").with(admin()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/pdf")))
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 500 && new String(pdfBytes, 0, 5).equals("%PDF-"));

        MvcResult csvRes = mvc.perform(get("/api/admin/analytics/export/csv?range=MONTH").with(admin()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andReturn();
        String csvText = csvRes.getResponse().getContentAsString();
        assertTrue(csvText.contains("Chitrangan Enterprises - Analytics Report"));
        assertTrue(csvText.contains("Website Visits,2"));

        // 4. Global Admin Search
        mvc.perform(get("/api/admin/search?q=admin").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // 5. Security: Customer & anonymous cannot access financial analytics or CMS
        mvc.perform(get("/api/admin/analytics/detailed"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/analytics/detailed").with(user("cust@example.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/cms/media").with(user("cust@example.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/search?q=test").with(user("emp@example.com").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void websiteCmsMediaLibraryDraftPreviewPublishAndContentCrud() throws Exception {
        // 1. Media Library upload, public fetch, metadata update, replace file, delete
        MvcResult mediaRes = mvc.perform(multipart("/api/admin/cms/media")
                        .file(new MockMultipartFile("file", "workshop.png", "image/png", PNG))
                        .param("altText", "Steel fabrication bay")
                        .param("description", "Main Pune workshop")
                        .param("sectionTag", "hero")
                        .with(admin()).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.altText").value("Steel fabrication bay"))
                .andExpect(jsonPath("$.url", startsWith("/api/public/media/")))
                .andReturn();
        long mediaId = idOf(mediaRes);

        mvc.perform(get("/api/public/media/" + mediaId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("image/png")));

        mvc.perform(put("/api/admin/cms/media/" + mediaId).with(admin()).with(csrf())
                        .contentType("application/json")
                        .content(json.writeValueAsString(Map.of("altText", "Updated bay", "description", "Updated", "sectionTag", "about"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.altText").value("Updated bay"));

        mvc.perform(multipart("/api/admin/cms/media/" + mediaId + "/file")
                        .file(new MockMultipartFile("file", "workshop2.png", "image/png", PNG))
                        .with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalName").value("workshop2.png"));

        // 2. Company Logo upload & removal
        mvc.perform(multipart("/api/admin/cms/company-logo")
                        .file(new MockMultipartFile("file", "logo.png", "image/png", PNG))
                        .with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['company.logoUrl']", startsWith("/api/public/media/")));

        mvc.perform(get("/api/public/cms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settings['company.logoUrl']", startsWith("/api/public/media/")));

        mvc.perform(delete("/api/admin/cms/company-logo").with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['company.logoUrl']").value(""));

        // 3. Homepage Draft -> Preview -> Publish workflow
        Map<String, Object> draftHome = Map.of(
                "heroHeading", "Heavy Structural Steel & Precision CNC",
                "heroSubtitle", "Custom-engineered fabrication across Pune.",
                "promoBannerEnabled", true,
                "promoBannerText", "Book Q2 structural fabrication slots today",
                "sectionsVisible", Map.of("services", true, "projects", true, "faqs", true)
        );
        mvc.perform(put("/api/admin/cms/blocks/homepage").with(admin()).with(csrf())
                        .contentType("application/json")
                        .content(json.writeValueAsString(draftHome)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasUnpublishedChanges").value(true));

        // Anonymous ?preview=true must NOT see draft
        mvc.perform(get("/api/public/cms?preview=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previewMode").value(false))
                .andExpect(jsonPath("$.homepage.heroHeading").doesNotExist());

        // Admin ?preview=true DOES see draft
        mvc.perform(get("/api/public/cms?preview=true").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previewMode").value(true))
                .andExpect(jsonPath("$.homepage.heroHeading").value("Heavy Structural Steel & Precision CNC"));

        // Publish -> now public sees it
        mvc.perform(post("/api/admin/cms/blocks/homepage/publish").with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasUnpublishedChanges").value(false));

        mvc.perform(get("/api/public/cms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.homepage.heroHeading").value("Heavy Structural Steel & Precision CNC"));

        // 4. Testimonials (with photo), FAQs, Announcements CRUD
        Map<String, Object> testiReq = Map.of(
                "authorName", "Suresh Kulkarni",
                "roleOrCompany", "Plant Head, Kalyani Auto",
                "projectOrPlace", "Chakan MIDC",
                "quote", "Delivered our 12,000 sq ft steel mezzanine ahead of schedule.",
                "rating", 5,
                "published", true,
                "sortOrder", 1
        );
        MvcResult tRes = mvc.perform(multipart("/api/admin/cms/testimonials")
                        .file(new MockMultipartFile("data", "", "application/json", json.writeValueAsBytes(testiReq)))
                        .file(new MockMultipartFile("photo", "suresh.png", "image/png", PNG))
                        .with(admin()).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.photoUrl", startsWith("/api/public/testimonials/")))
                .andReturn();
        long tId = idOf(tRes);

        mvc.perform(get("/api/public/testimonials/" + tId + "/photo"))
                .andExpect(status().isOk());

        MvcResult faqRes = postJson("/api/admin/cms/faqs", admin(), Map.of(
                "question", "Do you provide GST-compliant invoices?",
                "answer", "Yes, all quotations and invoices include full GST breakdown and downloadable PDFs.",
                "category", "Billing",
                "published", true,
                "sortOrder", 1))
                .andExpect(status().isCreated())
                .andReturn();
        long faqId = idOf(faqRes);

        MvcResult annRes = postJson("/api/admin/cms/announcements", admin(), Map.of(
                "title", "New CNC Bay Open",
                "message", "Expanded laser cutting capacity in Pune.",
                "linkText", "Request Quote",
                "linkUrl", "/quote.html",
                "active", true))
                .andExpect(status().isCreated())
                .andReturn();
        long annId = idOf(annRes);

        mvc.perform(get("/api/public/cms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testimonials[?(@.authorName=='Suresh Kulkarni')]", hasSize(1)))
                .andExpect(jsonPath("$.faqs[?(@.question=='Do you provide GST-compliant invoices?')]", hasSize(1)))
                .andExpect(jsonPath("$.announcements[?(@.title=='New CNC Bay Open')]", hasSize(1)));

        // Cleanup CMS items and verify audit trail logged CMS actions
        mvc.perform(delete("/api/admin/cms/testimonials/" + tId).with(admin()).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/cms/faqs/" + faqId).with(admin()).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/cms/announcements/" + annId).with(admin()).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/cms/media/" + mediaId).with(admin()).with(csrf())).andExpect(status().isNoContent());

        mvc.perform(get("/api/admin/activity?page=0&size=20").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.action=='CMS_PUBLISHED')]", not(empty())));
    }
}
