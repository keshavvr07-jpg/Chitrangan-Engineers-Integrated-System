package com.fabrication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicAndContentIntegrationTest extends IntegrationTestBase {

    @Test
    void contactFormStoresMessageAndAdminCanManageIt() throws Exception {
        mvc.perform(post("/api/public/contact").with(csrf()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("name", "Asha Patil", "email", "asha@example.com", "phone", "98765 43210", "message", "Need a quote for office interiors"))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/public/contact").with(csrf()).contentType("application/json").content("{\"name\":\"\",\"email\":\"bad\",\"message\":\"\"}"))
                .andExpect(status().isBadRequest());

        String body = getAs("/api/admin/messages", admin()).andExpect(status().isOk()).andExpect(content().string(containsString("Need a quote for office interiors")))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).get(0).get("id").asLong();
        postJson("/api/admin/messages/" + id + "/seen?value=true", admin(), Map.of()).andExpect(jsonPath("$.seen").value(true));
        mvc.perform(delete("/api/admin/messages/" + id).with(admin()).with(csrf())).andExpect(status().isNoContent());
        getAs("/api/admin/messages", admin()).andExpect(status().isOk()).andExpect(content().string(not(containsString("Need a quote for office interiors"))));
    }

    @Test
    void galleryUploadIsValidatedPublishedAndServed() throws Exception {
        MockMultipartFile good = new MockMultipartFile("image", "site photo.png", "image/png", PNG);
        String url = json.readTree(mvc.perform(multipart("/api/admin/gallery").file(good).param("title", "Pune Warehouse Shed").param("category", "Fabrication")
                        .param("description", "30x60 ft shed").param("featured", "true").with(admin()).with(csrf()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.imageUrl", startsWith("/media/gallery/"))).andExpect(jsonPath("$.published").value(true))
                .andReturn().getResponse().getContentAsString()).get("imageUrl").asText();

        mvc.perform(get("/api/public/gallery")).andExpect(status().isOk()).andExpect(content().string(containsString("Pune Warehouse Shed")));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(header().string("Content-Type", containsString("image/png")));

        MockMultipartFile fake = new MockMultipartFile("image", "evil.png", "image/png", "<script>alert(1)</script>".getBytes());
        mvc.perform(multipart("/api/admin/gallery").file(fake).param("title", "Fake").param("category", "Fabrication").with(admin()).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("images are allowed")));
        mvc.perform(multipart("/api/admin/gallery").param("title", "No image").param("category", "Fabrication").with(admin()).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/admin/gallery").file(good).param("title", "Hidden Draft Project").param("category", "Civil").param("published", "false").with(admin()).with(csrf()))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/public/gallery")).andExpect(content().string(not(containsString("Hidden Draft Project"))));
        getAs("/api/admin/gallery", admin()).andExpect(content().string(containsString("Hidden Draft Project")));
    }

    @Test
    void customerAttachmentsAreValidatedAndOnlyOwnerAndAdminCanDownloadThem() throws Exception {
        String owner = newCustomer();
        String other = newCustomer();
        long sid = firstActiveServiceId();

        String body = submitEnquiry(owner, List.of(sid), new MockMultipartFile("files", "drawing.pdf", "application/pdf", PDF)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.attachments.length()").value(1)).andReturn().getResponse().getContentAsString();
        long eid = json.readTree(body).get("id").asLong();
        long aid = json.readTree(body).get("attachments").get(0).get("id").asLong();

        getAs("/api/customer/enquiries/" + eid + "/attachments/" + aid, customer(owner)).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment"))).andExpect(header().string("X-Content-Type-Options", "nosniff"));
        getAs("/api/admin/enquiries/" + eid + "/attachments/" + aid, admin()).andExpect(status().isOk());
        getAs("/api/customer/enquiries/" + eid + "/attachments/" + aid, customer(other)).andExpect(status().isNotFound());

        submitEnquiry(other, List.of(sid), new MockMultipartFile("files", "notes.txt", "text/plain", "just text".getBytes()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("allowed")));
        getAs("/api/customer/enquiries", customer(other)).andExpect(jsonPath("$.length()").value(0));

        MockMultipartFile f = new MockMultipartFile("files", "a.pdf", "application/pdf", PDF);
        submitEnquiry(other, List.of(sid), f, f, f, f).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("up to 3")));
    }

    @Test
    void settingsAreEditableAndValidated() throws Exception {
        mvc.perform(get("/api/public/settings")).andExpect(status().isOk()).andExpect(jsonPath("$['company.name']").value("Chitrangan Enterprises"))
                .andExpect(jsonPath("$['company.established']").value("2012")).andExpect(jsonPath("$['company.address']", containsString("Sagar Arcade")));
        putJson("/api/admin/settings", admin(), Map.of("company.mapEmbedUrl", "https://evil.example.com/x")).andExpect(status().isBadRequest());
        putJson("/api/admin/settings", admin(), Map.of("company.email", "not-an-email")).andExpect(status().isBadRequest());
        putJson("/api/admin/settings", admin(), Map.of("company.hours", "Mon-Sat 10:00-19:00", "company.whatsapp", "+91 98900 00000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$['company.whatsapp']").value("919890000000")).andExpect(jsonPath("$['company.hours']").value("Mon-Sat 10:00-19:00"));
    }

    @Test
    void adminCatalogueCanCreateCategoriesAndEditServices() throws Exception {
        long cid = idOf(postJson("/api/admin/categories", admin(), Map.of("name", "Test Category Alpha", "description", "d", "icon", "bi-star", "sortOrder", 50, "active", true))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.slug").value("test-category-alpha")).andReturn());
        long sid = idOf(postJson("/api/admin/services", admin(), Map.of("categoryId", cid, "name", "Alpha Service", "description", "desc", "sortOrder", 1, "active", true))
                .andExpect(status().isCreated()).andReturn());
        putJson("/api/admin/services/" + sid, admin(), Map.of("categoryId", cid, "name", "Alpha Service Renamed", "description", "new", "sortOrder", 2, "active", true))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Alpha Service Renamed"));
        mvc.perform(delete("/api/admin/services/" + sid).with(admin()).with(csrf())).andExpect(status().isNoContent());
        putJson("/api/admin/categories/" + cid, admin(), Map.of("name", "Test Category Alpha", "description", "d", "icon", "bi-star", "sortOrder", 50, "active", false)).andExpect(status().isOk());
        mvc.perform(get("/api/public/catalog")).andExpect(content().string(not(containsString("Test Category Alpha"))));
    }

    @Test
    void adminCanSearchAndEditCustomersButNotDeleteOnesWithEnquiries() throws Exception {
        String email = newCustomer();
        createEnquiry(email);
        String page = getAs("/api/admin/customers?q=" + email, admin()).andExpect(jsonPath("$.totalElements").value(1)).andReturn().getResponse().getContentAsString();
        long id = json.readTree(page).get("content").get(0).get("id").asLong();
        mvc.perform(delete("/api/admin/customers/" + id).with(admin()).with(csrf())).andExpect(status().isConflict());

        String lonely = newCustomer();
        long lonelyId = json.readTree(getAs("/api/admin/customers?q=" + lonely, admin()).andReturn().getResponse().getContentAsString()).get("content").get(0).get("id").asLong();
        mvc.perform(delete("/api/admin/customers/" + lonelyId).with(admin()).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void dashboardCountsComeFromTheDatabase() throws Exception {
        String email = newCustomer();
        long eid = createEnquiry(email);
        createSentQuotation(eid);
        getAs("/api/admin/dashboard", admin()).andExpect(status().isOk()).andExpect(jsonPath("$.customers").isNumber()).andExpect(jsonPath("$.pendingQuotations").isNumber())
                .andExpect(jsonPath("$.recent.length()").isNumber());
        getAs("/api/customer/dashboard", customer(email)).andExpect(jsonPath("$.enquiries").value(1)).andExpect(jsonPath("$.awaitingDecision").value(1))
                .andExpect(jsonPath("$.awaiting[0].enquiryNo", startsWith("ENQ-")));
    }
}
