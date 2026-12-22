package com.fabrication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProfilePhotoIntegrationTest extends IntegrationTestBase {

    @Test
    void customerCanRegisterWithProfilePhotoAndManageIt() throws Exception {
        String email = "photo_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        Map<String, Object> reg = Map.of(
                "fullName", "Photo Customer",
                "email", email,
                "phone", "9876543210",
                "companyName", "Steel Works",
                "password", "Passw0rd123"
        );
        MockMultipartFile dataPart = new MockMultipartFile("data", "", "application/json", json.writeValueAsBytes(reg));
        MockMultipartFile photoPart = new MockMultipartFile("photo", "avatar.png", "image/png", PNG);

        mvc.perform(multipart("/api/auth/register").file(dataPart).file(photoPart).with(csrf()))
                .andExpect(status().isCreated());

        // Profile shows uploaded photo
        MvcResult prof = getAs("/api/account/profile", customer(email))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(true))
                .andExpect(jsonPath("$.profilePhotoUrl", containsString("/api/media/avatars/")))
                .andReturn();
        long userId = idOf(prof);
        String photoUrl = json.readTree(prof.getResponse().getContentAsString()).get("profilePhotoUrl").asText();

        // Owner and admin can fetch the PNG image
        getAs(photoUrl, customer(email))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));
        getAs(photoUrl, admin())
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));

        // Another customer cannot view this customer's avatar
        String otherEmail = newCustomer();
        getAs("/api/media/avatars/" + userId, customer(otherEmail))
                .andExpect(status().isNotFound());

        // Replace photo with JPEG magic bytes
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};
        mvc.perform(multipart("/api/account/profile-photo")
                        .file(new MockMultipartFile("photo", "new.jpg", "image/jpeg", jpg))
                        .with(customer(email)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(true));

        getAs("/api/media/avatars/" + userId, customer(email))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));

        // Reject unsafe script disguised as image
        mvc.perform(multipart("/api/account/profile-photo")
                        .file(new MockMultipartFile("photo", "evil.jpg", "image/jpeg", "<script>alert(1)</script>".getBytes()))
                        .with(customer(email)).with(csrf()))
                .andExpect(status().isBadRequest());

        // Remove photo -> returns default SVG avatar gracefully
        mvc.perform(delete("/api/account/profile-photo").with(customer(email)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(false))
                .andExpect(jsonPath("$.profilePhotoUrl").value("/images/default-avatar.svg"));

        getAs("/api/media/avatars/" + userId, customer(email))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));

        // Admin can upload and remove a user's photo
        mvc.perform(multipart("/api/admin/users/" + userId + "/profile-photo")
                        .file(new MockMultipartFile("photo", "admin_set.png", "image/png", PNG))
                        .with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(true));

        mvc.perform(delete("/api/admin/users/" + userId + "/profile-photo").with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(false));
    }
}
