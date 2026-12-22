package com.fabrication;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The core business flow: enquiry -> quotation -> customer approval -> project -> customer tracking. */
class WorkflowIntegrationTest extends IntegrationTestBase {

    @Test
    void fullWorkflowFromEnquiryToCustomerProjectTracking() throws Exception {
        String email = newCustomer();
        long eid = createEnquiry(email);

        getAs("/api/admin/enquiries/" + eid, admin()).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW")).andExpect(jsonPath("$.enquiryNo", startsWith("ENQ-")));

        long qid = createQuotation(eid, LocalDate.now().plusDays(10));
        getAs("/api/admin/quotations/" + qid, admin()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.materialCost").value(1000.0)).andExpect(jsonPath("$.labourCost").value(2000.0))
                .andExpect(jsonPath("$.subtotal").value(3400.0)).andExpect(jsonPath("$.gstAmount").value(612.0)).andExpect(jsonPath("$.total").value(4012.0));

        // A draft is invisible to the customer.
        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(jsonPath("$.quotations.length()").value(0));
        postJson("/api/customer/quotations/" + qid + "/decision", customer(email), Map.of("decision", "ACCEPT")).andExpect(status().isNotFound());

        postJson("/api/admin/quotations/" + qid + "/send", admin(), Map.of()).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SENT"));
        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(jsonPath("$.status").value("QUOTATION_SENT"))
                .andExpect(jsonPath("$.quotations.length()").value(1)).andExpect(jsonPath("$.quotations[0].total").value(4012.0));

        // A sent quotation is frozen: it can no longer be edited.
        putJson("/api/admin/quotations/" + qid, admin(), quotationBody(LocalDate.now().plusDays(10))).andExpect(status().isConflict());

        postJson("/api/customer/quotations/" + qid + "/decision", customer(email), Map.of("decision", "ACCEPT"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED")).andExpect(jsonPath("$.decidedBy").value(email));
        postJson("/api/customer/quotations/" + qid + "/decision", customer(email), Map.of("decision", "REJECT")).andExpect(status().isConflict());

        long pid = idOf(postJson("/api/admin/quotations/" + qid + "/project", admin(), Map.of("startDate", LocalDate.now().toString(), "expectedCompletion", LocalDate.now().plusDays(30).toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.projectNo", startsWith("PRJ-"))).andExpect(jsonPath("$.contractValue").value(4012.0)).andReturn());
        postJson("/api/admin/quotations/" + qid + "/project", admin(), Map.of()).andExpect(status().isConflict());

        postJson("/api/admin/projects/" + pid + "/updates", admin(), Map.of("message", "Foundation work completed", "progressPercent", 40, "visibleToCustomer", true))
                .andExpect(status().isOk()).andExpect(jsonPath("$.progressPercent").value(40)).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        postJson("/api/admin/projects/" + pid + "/updates", admin(), Map.of("message", "Internal: supplier delay", "progressPercent", 45, "visibleToCustomer", false))
                .andExpect(status().isOk());
        postJson("/api/admin/projects/" + pid + "/milestones", admin(), Map.of("title", "Roof sheets fixed", "dueDate", LocalDate.now().plusDays(20).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.milestones.length()").value(1));

        getAs("/api/customer/projects", customer(email)).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].progressPercent").value(45));
        getAs("/api/customer/projects/" + pid, customer(email)).andExpect(status().isOk())
                .andExpect(jsonPath("$.updates.length()").value(2))
                .andExpect(content().string(containsString("Foundation work completed")))
                .andExpect(content().string(not(containsString("supplier delay"))));
        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(jsonPath("$.status").value("PROJECT_CREATED")).andExpect(jsonPath("$.projectId").value(pid));
        getAs("/api/admin/projects/" + pid, admin()).andExpect(jsonPath("$.updates.length()").value(3));
    }

    @Test
    void anotherCustomerCannotSeeOrDecideAnything() throws Exception {
        String owner = newCustomer();
        String other = newCustomer();
        long eid = createEnquiry(owner);
        long qid = createSentQuotation(eid);
        postJson("/api/customer/quotations/" + qid + "/decision", customer(owner), Map.of("decision", "ACCEPT")).andExpect(status().isOk());
        long pid = idOf(postJson("/api/admin/quotations/" + qid + "/project", admin(), Map.of()).andExpect(status().isCreated()).andReturn());

        getAs("/api/customer/enquiries/" + eid, customer(other)).andExpect(status().isNotFound());
        getAs("/api/customer/projects/" + pid, customer(other)).andExpect(status().isNotFound());
        postJson("/api/customer/quotations/" + qid + "/decision", customer(other), Map.of("decision", "REJECT")).andExpect(status().isNotFound());
        getAs("/api/customer/enquiries", customer(other)).andExpect(jsonPath("$.length()").value(0));
        getAs("/api/customer/projects", customer(other)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void revisionRequiresReapprovalAndSupersedesTheOldQuotation() throws Exception {
        String email = newCustomer();
        long eid = createEnquiry(email);
        long q1 = createSentQuotation(eid);

        postJson("/api/customer/quotations/" + q1 + "/decision", customer(email), Map.of("decision", "REQUEST_REVISION")).andExpect(status().isBadRequest());
        postJson("/api/customer/quotations/" + q1 + "/decision", customer(email), Map.of("decision", "REQUEST_REVISION", "comment", "Please lower the transport cost"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REVISION_REQUESTED")).andExpect(jsonPath("$.customerComment").value("Please lower the transport cost"));

        long q2 = idOf(postJson("/api/admin/quotations/" + q1 + "/revise", admin(), Map.of()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.revisionNo").value(2)).andExpect(jsonPath("$.status").value("DRAFT")).andReturn());
        postJson("/api/admin/quotations/" + q1 + "/revise", admin(), Map.of()).andExpect(status().isConflict());

        Map<String, Object> cheaper = new java.util.HashMap<>(quotationBody(LocalDate.now().plusDays(12)));
        cheaper.put("transportation", 100);
        putJson("/api/admin/quotations/" + q2, admin(), cheaper).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(3540.0));
        postJson("/api/admin/quotations/" + q2 + "/send", admin(), Map.of()).andExpect(status().isOk());

        getAs("/api/admin/quotations/" + q1, admin()).andExpect(jsonPath("$.status").value("SUPERSEDED"));
        postJson("/api/customer/quotations/" + q1 + "/decision", customer(email), Map.of("decision", "ACCEPT")).andExpect(status().isConflict());
        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(jsonPath("$.quotations.length()").value(2));

        postJson("/api/admin/quotations/" + q1 + "/project", admin(), Map.of()).andExpect(status().isConflict());
        postJson("/api/customer/quotations/" + q2 + "/decision", customer(email), Map.of("decision", "ACCEPT")).andExpect(status().isOk());
        postJson("/api/admin/quotations/" + q2 + "/project", admin(), Map.of()).andExpect(status().isCreated()).andExpect(jsonPath("$.contractValue").value(3540.0));
    }

    @Test
    void rejectedQuotationKeepsTheCustomersComment() throws Exception {
        String email = newCustomer();
        long eid = createEnquiry(email);
        long qid = createSentQuotation(eid);
        postJson("/api/customer/quotations/" + qid + "/decision", customer(email), Map.of("decision", "REJECT", "comment", "Over our budget"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED")).andExpect(jsonPath("$.customerComment").value("Over our budget"));
        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(jsonPath("$.status").value("REJECTED"));
        postJson("/api/admin/quotations/" + qid + "/project", admin(), Map.of()).andExpect(status().isConflict());
    }

    @Test
    void expiredQuotationCannotBeAcceptedButAdminCanOverrideWithAReason() throws Exception {
        String email = newCustomer();
        long eid = createEnquiry(email);
        long qid = createSentQuotation(eid);
        jdbc.update("update quotations set valid_until = ? where id = ?", java.sql.Date.valueOf(LocalDate.now().minusDays(1)), qid);

        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(jsonPath("$.quotations[0].expired").value(true));
        postJson("/api/customer/quotations/" + qid + "/decision", customer(email), Map.of("decision", "ACCEPT"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("expired")));

        postJson("/api/admin/quotations/" + qid + "/override", admin(), Map.of("decision", "ACCEPTED", "reason", "short")).andExpect(status().isBadRequest());
        postJson("/api/admin/quotations/" + qid + "/override", admin(), Map.of("decision", "ACCEPTED", "reason", "Customer confirmed by phone on site visit"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.overrideReason").value("Customer confirmed by phone on site visit"))
                .andExpect(jsonPath("$.overriddenBy").value("admin@test.local")).andExpect(jsonPath("$.overriddenAt").exists());
        getAs("/api/admin/activity", admin()).andExpect(content().string(containsString("QUOTATION_OVERRIDE")));
    }

    @Test
    void inactiveServicesCannotBeSelectedInNewEnquiries() throws Exception {
        long categoryId = categoryRepo.findAll().get(0).getId();
        long sid = idOf(postJson("/api/admin/services", admin(), Map.of("categoryId", categoryId, "name", "Suggested inactive idea", "description", "", "sortOrder", 99, "active", false))
                .andExpect(status().isCreated()).andReturn());
        String email = newCustomer();

        getAs("/api/public/catalog", admin()).andExpect(content().string(not(containsString("Suggested inactive idea"))));
        submitEnquiry(email, List.of(sid)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("not available")));

        postJson("/api/admin/services/" + sid + "/active?value=true", admin(), Map.of()).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
        submitEnquiry(email, List.of(sid)).andExpect(status().isCreated());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/services/" + sid).with(admin())
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isConflict());
    }

    @Test
    void customersNeverSeeInternalAdminRemarksAndStatusRulesAreEnforced() throws Exception {
        String email = newCustomer();
        long eid = createEnquiry(email);
        putJson("/api/admin/enquiries/" + eid, admin(), Map.of("status", "IN_REVIEW", "priority", "HIGH", "adminRemarks", "internal only: tight budget", "followUpDate", LocalDate.now().plusDays(3).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.adminRemarks").value("internal only: tight budget")).andExpect(jsonPath("$.priority").value("HIGH"));
        getAs("/api/customer/enquiries/" + eid, customer(email)).andExpect(status().isOk()).andExpect(content().string(not(containsString("internal only"))));
        putJson("/api/admin/enquiries/" + eid, admin(), Map.of("status", "ACCEPTED", "priority", "HIGH")).andExpect(status().isBadRequest());
        getAs("/api/admin/enquiries?status=IN_REVIEW&q=" + email, admin()).andExpect(jsonPath("$.totalElements").value(1));
    }
}
