package com.fabrication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityAccessTest extends IntegrationTestBase {

    @Test
    void applicationStartsAndAdminAndTenCategoriesAreSeeded() throws Exception {
        mvc.perform(get("/api/public/catalog")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].services.length()", greaterThanOrEqualTo(7)));
    }

    @Test
    void anonymousUsersCannotReachPrivateApisOrPages() throws Exception {
        mvc.perform(get("/api/customer/enquiries")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/account/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/not-a-real-endpoint")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/index.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/portal/index.html")).andExpect(status().is3xxRedirection());
    }

    @Test
    void rolesAreSeparated() throws Exception {
        getAs("/api/admin/dashboard", customer("someone@example.com")).andExpect(status().isForbidden());
        getAs("/api/customer/dashboard", admin()).andExpect(status().isForbidden());
        getAs("/api/admin/dashboard", admin()).andExpect(status().isOk()).andExpect(jsonPath("$.customers").exists());
    }

    @Test
    void writesWithoutACsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/api/public/contact").contentType("application/json").content("{\"name\":\"A\",\"email\":\"a@b.co\",\"message\":\"hello\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void csrfEndpointIssuesATokenToTheBrowser() throws Exception {
        mvc.perform(get("/api/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.headerName", anyOf(is("X-XSRF-TOKEN"), is("X-CSRF-TOKEN")))).andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void adminCanLogInWithTheConfiguredPasswordAndGetsASession() throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login").with(csrf()).param("email", "admin@test.local").param("password", "TestAdmin#2026"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN")).andExpect(jsonPath("$.redirect").value("/admin/index.html")).andReturn();
        MockHttpSession session = (MockHttpSession) res.getRequest().getSession(false);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.authenticated").value(true)).andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(get("/api/admin/dashboard").session(session)).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordIsRejectedWithAGenericMessage() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", "admin@test.local").param("password", "nope"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Incorrect email or password."));
        mvc.perform(get("/api/auth/me")).andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void customerRegistrationValidatesAndRejectsDuplicates() throws Exception {
        String email = newCustomer();
        postJson("/api/auth/register", user("x").roles("NONE"), Map.of("fullName", "Dup", "email", email, "phone", "9999999999", "password", "Passw0rd123"))
                .andExpect(status().isConflict());
        postJson("/api/auth/register", user("x").roles("NONE"), Map.of("fullName", "Weak", "email", "weak@example.com", "phone", "9999999999", "password", "short"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password").exists());
        postJson("/api/auth/register", user("x").roles("NONE"), Map.of("fullName", "Bad", "email", "not-an-email", "phone", "abc", "password", "Passw0rd123"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists()).andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    void registeredCustomerCanLogInButADisabledOneCannot() throws Exception {
        String email = newCustomer();
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("password", "Passw0rd123"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("CUSTOMER")).andExpect(jsonPath("$.redirect").value("/portal/index.html"));

        long id = json.readTree(getAs("/api/admin/customers?q=" + email, admin()).andReturn().getResponse().getContentAsString()).get("content").get(0).get("id").asLong();
        putJson("/api/admin/customers/" + id, admin(), Map.of("fullName", "Test Customer", "phone", "9999999999", "enabled", false)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("password", "Passw0rd123"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message", containsString("disabled")));
    }

    @Test
    void customerCanEditProfileAndChangePassword() throws Exception {
        String email = newCustomer();
        putJson("/api/account/profile", customer(email), Map.of("fullName", "Renamed Customer", "phone", "9888877777", "companyName", "Acme Builders", "address", "Pune"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Renamed Customer")).andExpect(jsonPath("$.companyName").value("Acme Builders"));
        postJson("/api/account/password", customer(email), Map.of("currentPassword", "wrong-password1", "newPassword", "NewPassw0rd1")).andExpect(status().isBadRequest());
        postJson("/api/account/password", customer(email), Map.of("currentPassword", "Passw0rd123", "newPassword", "NewPassw0rd1")).andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("password", "NewPassw0rd1")).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("password", "Passw0rd123")).andExpect(status().isUnauthorized());
    }
}
