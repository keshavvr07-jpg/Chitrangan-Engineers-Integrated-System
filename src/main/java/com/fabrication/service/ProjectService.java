package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.*;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.dto.Views.ProjectDetail;
import com.fabrication.dto.Views.ProjectSummary;
import com.fabrication.entity.*;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.ProjectRepository;
import com.fabrication.repository.QuotationRepository;
import com.fabrication.util.Numbers;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ProjectService {
    private final ProjectRepository projects;
    private final QuotationRepository quotes;
    private final AppUserRepository users;
    private final ActivityLogService log;

    public ProjectService(ProjectRepository projects, QuotationRepository quotes, AppUserRepository users, ActivityLogService log) {
        this.projects = projects; this.quotes = quotes; this.users = users; this.log = log;
    }

    /** A project can only be created from an ACCEPTED quotation, once. Its contract value is copied and cannot drift. */
    @Transactional
    public ProjectDetail createFromQuotation(Long quotationId, ProjectCreateRequest r, String actor) {
        Quotation q = quotes.findById(quotationId).orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (q.getStatus() != QuotationStatus.ACCEPTED) throw new ConflictException("Only an accepted quotation can become a project.");
        if (projects.existsByQuotationId(quotationId)) throw new ConflictException("A project has already been created from this quotation.");
        checkDates(r.startDate(), r.expectedCompletion());
        Enquiry e = q.getEnquiry();
        Project p = new Project();
        p.setCustomer(e.getCustomer());
        p.setQuotation(q);
        p.setTitle(notBlank(r.title()) ? r.title().trim() : e.getTitle());
        p.setDescription(e.getDescription());
        p.setSiteAddress(notBlank(r.siteAddress()) ? r.siteAddress().trim() : e.getSiteAddress());
        p.setStartDate(r.startDate());
        p.setExpectedCompletion(r.expectedCompletion());
        p.setContractValue(q.getTotal());
        p = projects.save(p);
        p.setProjectNo(Numbers.projectNo(p.getId()));
        ProjectUpdate first = new ProjectUpdate();
        first.setProject(p);
        first.setAuthor(actor);
        first.setProgressPercent(0);
        first.setVisibleToCustomer(true);
        first.setMessage("Project created from approved quotation " + q.getQuotationNo() + " (revision " + q.getRevisionNo() + ").");
        p.getUpdates().add(first);
        e.setStatus(EnquiryStatus.PROJECT_CREATED);
        p = projects.saveAndFlush(p);
        log.log(actor, "PROJECT_CREATED", "Project", p.getId(), p.getProjectNo() + " from " + q.getQuotationNo() + " rev " + q.getRevisionNo());
        return Mapper.projectDetail(p, true);
    }

    @Transactional
    public ProjectDetail update(Long id, ProjectEditRequest r, String actor) {
        Project p = find(id);
        checkDates(r.startDate(), r.expectedCompletion());
        p.setTitle(r.title().trim());
        p.setDescription(r.description().trim());
        p.setSiteAddress(r.siteAddress().trim());
        p.setStartDate(r.startDate());
        p.setExpectedCompletion(r.expectedCompletion());
        p.setStatus(r.status());
        p.setActualCompletion(r.actualCompletion());
        if (r.status() == ProjectStatus.COMPLETED) {
            p.setProgressPercent(100);
            if (p.getActualCompletion() == null) p.setActualCompletion(LocalDate.now());
        }
        log.log(actor, "PROJECT_UPDATED", "Project", p.getId(), p.getProjectNo() + " status=" + r.status());
        return Mapper.projectDetail(p, true);
    }

    @Transactional
    public ProjectDetail addProgress(Long id, ProgressRequest r, String actor) {
        Project p = find(id);
        if (p.getStatus() == ProjectStatus.CANCELLED) throw new ConflictException("This project is cancelled.");
        ProjectUpdate u = new ProjectUpdate();
        u.setProject(p);
        u.setAuthor(actor);
        u.setMessage(r.message().trim());
        u.setProgressPercent(r.progressPercent());
        u.setVisibleToCustomer(r.visibleToCustomer());
        p.getUpdates().add(0, u);
        p.setProgressPercent(r.progressPercent());
        if (r.progressPercent() > 0 && p.getStatus() == ProjectStatus.PLANNED) {
            p.setStatus(ProjectStatus.IN_PROGRESS);
            if (p.getStartDate() == null) p.setStartDate(LocalDate.now());
        }
        if (r.progressPercent() == 100 && p.getStatus() != ProjectStatus.COMPLETED) {
            p.setStatus(ProjectStatus.COMPLETED);
            if (p.getActualCompletion() == null) p.setActualCompletion(LocalDate.now());
        }
        p = projects.saveAndFlush(p);
        log.log(actor, "PROJECT_PROGRESS", "Project", p.getId(), p.getProjectNo() + " " + r.progressPercent() + "%");
        return Mapper.projectDetail(p, true);
    }

    @Transactional
    public ProjectDetail addMilestone(Long id, MilestoneRequest r, String actor) {
        Project p = find(id);
        ProjectMilestone m = new ProjectMilestone();
        m.setProject(p);
        m.setTitle(r.title().trim());
        m.setDueDate(r.dueDate());
        p.getMilestones().add(m);
        p = projects.saveAndFlush(p);
        log.log(actor, "MILESTONE_ADDED", "Project", p.getId(), p.getProjectNo() + ": " + m.getTitle());
        return Mapper.projectDetail(p, true);
    }

    @Transactional
    public ProjectDetail toggleMilestone(Long projectId, Long milestoneId, String actor) {
        Project p = find(projectId);
        ProjectMilestone m = p.getMilestones().stream().filter(x -> x.getId().equals(milestoneId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Milestone not found."));
        m.setCompleted(!m.isCompleted());
        m.setCompletedAt(m.isCompleted() ? LocalDateTime.now() : null);
        log.log(actor, "MILESTONE_TOGGLED", "Project", p.getId(), p.getProjectNo() + ": " + m.getTitle() + (m.isCompleted() ? " done" : " reopened"));
        return Mapper.projectDetail(p, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectSummary> search(ProjectStatus status, String q, int page, int size) {
        Specification<Project> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                Join<Project, AppUser> c = root.join("customer");
                p.add(cb.or(cb.like(cb.lower(root.get("projectNo")), like), cb.like(cb.lower(root.get("title")), like), cb.like(cb.lower(c.get("fullName")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.of(projects.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(Mapper::projectSummary));
    }

    @Transactional(readOnly = true)
    public ProjectDetail adminDetail(Long id) { return Mapper.projectDetail(find(id), true); }

    @Transactional(readOnly = true)
    public List<ProjectSummary> listForCustomer(String email) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        return projects.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream().map(Mapper::projectSummary).toList();
    }

    @Transactional(readOnly = true)
    public ProjectDetail detailForCustomer(String email, Long id) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        Project p = projects.findByIdAndCustomerId(id, c.getId()).orElseThrow(() -> new NotFoundException("Project not found."));
        return Mapper.projectDetail(p, false);
    }

    private Project find(Long id) { return projects.findById(id).orElseThrow(() -> new NotFoundException("Project not found.")); }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }

    private static void checkDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) throw new BadRequestException("Expected completion cannot be before the start date.");
    }
}
