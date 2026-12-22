package com.fabrication.controller;

import com.fabrication.dto.Requests.*;
import com.fabrication.dto.Views.*;
import com.fabrication.entity.EnquiryStatus;
import com.fabrication.entity.ProjectStatus;
import com.fabrication.service.EnquiryService;
import com.fabrication.service.ProjectService;
import com.fabrication.service.QuotationService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/** Enquiry -> quotation -> project handling for the admin. */
@RestController
@RequestMapping("/api/admin")
public class AdminWorkflowController {
    private final EnquiryService enquiries;
    private final QuotationService quotations;
    private final ProjectService projects;

    public AdminWorkflowController(EnquiryService enquiries, QuotationService quotations, ProjectService projects) {
        this.enquiries = enquiries; this.quotations = quotations; this.projects = projects;
    }

    // ---- enquiries ----
    @GetMapping("/enquiries")
    public PageResponse<EnquirySummary> enquiries(@RequestParam(required = false) EnquiryStatus status, @RequestParam(required = false) String q,
                                                  @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return enquiries.search(status, q, page, size);
    }

    @GetMapping("/enquiries/{id}") public EnquiryDetail enquiry(@PathVariable Long id) { return enquiries.adminDetail(id); }

    @PutMapping("/enquiries/{id}")
    public EnquiryDetail updateEnquiry(Principal p, @PathVariable Long id, @Valid @RequestBody EnquiryUpdateRequest r) { return enquiries.adminUpdate(id, r, p.getName()); }

    @GetMapping("/enquiries/{eid}/attachments/{aid}")
    public ResponseEntity<Resource> attachment(@PathVariable Long eid, @PathVariable Long aid) { return Responses.download(enquiries.attachmentForAdmin(eid, aid)); }

    // ---- quotations ----
    @PostMapping("/enquiries/{id}/quotations")
    @ResponseStatus(HttpStatus.CREATED)
    public QuotationView createQuotation(Principal p, @PathVariable Long id, @Valid @RequestBody QuotationRequest r) { return quotations.create(id, r, p.getName()); }

    @GetMapping("/quotations/{id}") public QuotationView quotation(@PathVariable Long id) { return quotations.get(id); }

    @PutMapping("/quotations/{id}")
    public QuotationView updateQuotation(Principal p, @PathVariable Long id, @Valid @RequestBody QuotationRequest r) { return quotations.update(id, r, p.getName()); }

    @PostMapping("/quotations/{id}/send") public QuotationView send(Principal p, @PathVariable Long id) { return quotations.send(id, p.getName()); }

    @PostMapping("/quotations/{id}/revise")
    @ResponseStatus(HttpStatus.CREATED)
    public QuotationView revise(Principal p, @PathVariable Long id) { return quotations.revise(id, p.getName()); }

    @PostMapping("/quotations/{id}/override")
    public QuotationView override(Principal p, @PathVariable Long id, @Valid @RequestBody OverrideRequest r) { return quotations.override(id, r, p.getName()); }

    @PostMapping("/quotations/{id}/project")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectDetail createProject(Principal p, @PathVariable Long id, @Valid @RequestBody ProjectCreateRequest r) { return projects.createFromQuotation(id, r, p.getName()); }

    // ---- projects ----
    @GetMapping("/projects")
    public PageResponse<ProjectSummary> projects(@RequestParam(required = false) ProjectStatus status, @RequestParam(required = false) String q,
                                                 @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return projects.search(status, q, page, size);
    }

    @GetMapping("/projects/{id}") public ProjectDetail project(@PathVariable Long id) { return projects.adminDetail(id); }

    @PutMapping("/projects/{id}")
    public ProjectDetail updateProject(Principal p, @PathVariable Long id, @Valid @RequestBody ProjectEditRequest r) { return projects.update(id, r, p.getName()); }

    @PostMapping("/projects/{id}/updates")
    public ProjectDetail progress(Principal p, @PathVariable Long id, @Valid @RequestBody ProgressRequest r) { return projects.addProgress(id, r, p.getName()); }

    @PostMapping("/projects/{id}/milestones")
    public ProjectDetail addMilestone(Principal p, @PathVariable Long id, @Valid @RequestBody MilestoneRequest r) { return projects.addMilestone(id, r, p.getName()); }

    @PostMapping("/projects/{id}/milestones/{mid}/toggle")
    public ProjectDetail toggleMilestone(Principal p, @PathVariable Long id, @PathVariable Long mid) { return projects.toggleMilestone(id, mid, p.getName()); }
}
