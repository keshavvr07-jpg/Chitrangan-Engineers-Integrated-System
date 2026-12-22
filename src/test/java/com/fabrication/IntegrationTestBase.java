package com.fabrication;

import com.fabrication.repository.ServiceCategoryRepository;
import com.fabrication.repository.ServiceItemRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Boots the whole application on an in-memory H2 database (see src/test/resources/application.properties). */
@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegrationTestBase {
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected ServiceItemRepository serviceRepo;
    @Autowired protected ServiceCategoryRepository categoryRepo;
    @Autowired protected JdbcTemplate jdbc;

    protected static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    protected static final byte[] PDF = "%PDF-1.4 test document".getBytes();

    protected RequestPostProcessor admin() { return user("admin@test.local").roles("ADMIN"); }
    protected RequestPostProcessor customer(String email) { return user(email).roles("CUSTOMER"); }

    protected ResultActions getAs(String url, RequestPostProcessor who) throws Exception { return mvc.perform(get(url).with(who)); }

    protected ResultActions postJson(String url, RequestPostProcessor who, Object body) throws Exception {
        return mvc.perform(post(url).with(who).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected ResultActions putJson(String url, RequestPostProcessor who, Object body) throws Exception {
        return mvc.perform(put(url).with(who).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected long idOf(MvcResult r) throws Exception { return json.readTree(r.getResponse().getContentAsString()).get("id").asLong(); }

    /** Registers a brand-new customer through the real API and returns the email. */
    protected String newCustomer() throws Exception {
        String email = "c" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fullName", "Test Customer", "email", email, "phone", "9999999999", "password", "Passw0rd123"))))
                .andExpect(status().isCreated());
        return email;
    }

    protected long firstActiveServiceId() { return serviceRepo.findByActiveTrueOrderBySortOrderAscNameAsc().get(0).getId(); }

    protected ResultActions submitEnquiry(String email, List<Long> serviceIds, MockMultipartFile... files) throws Exception {
        Map<String, Object> data = Map.of("serviceIds", serviceIds, "title", "Warehouse shed", "description", "Need a 20x40 ft shed with roofing.",
                "siteAddress", "Plot 5, Hadapsar, Pune", "priority", "NORMAL");
        MockMultipartHttpServletRequestBuilder b = multipart("/api/customer/enquiries")
                .file(new MockMultipartFile("data", "", "application/json", json.writeValueAsBytes(data)));
        for (MockMultipartFile f : files) b.file(f);
        return mvc.perform(b.with(customer(email)).with(csrf()));
    }

    protected long createEnquiry(String email) throws Exception {
        return idOf(submitEnquiry(email, List.of(firstActiveServiceId())).andExpect(status().isCreated()).andReturn());
    }

    /** Material 10 x 100 = 1000, labour 1 x 2000 = 2000, transport 500, discount 100 -> subtotal 3400, GST 18% = 612, total 4012. */
    protected Map<String, Object> quotationBody(LocalDate validUntil) {
        return Map.of(
                "items", List.of(
                        Map.of("costType", "MATERIAL", "description", "Steel angles and sheets", "quantity", 10, "unit", "kg", "unitRate", 100),
                        Map.of("costType", "LABOUR", "description", "Fabrication and erection", "quantity", 1, "unit", "lot", "unitRate", 2000)),
                "transportation", 500, "installation", 0, "otherCharges", 0, "discount", 100, "gstPercent", 18,
                "validUntil", validUntil.toString(), "terms", "50% advance, balance on completion.");
    }

    protected long createQuotation(long enquiryId, LocalDate validUntil) throws Exception {
        return idOf(postJson("/api/admin/enquiries/" + enquiryId + "/quotations", admin(), quotationBody(validUntil)).andExpect(status().isCreated()).andReturn());
    }

    protected long createSentQuotation(long enquiryId) throws Exception {
        long qid = createQuotation(enquiryId, LocalDate.now().plusDays(10));
        postJson("/api/admin/quotations/" + qid + "/send", admin(), Map.of()).andExpect(status().isOk());
        return qid;
    }
}
