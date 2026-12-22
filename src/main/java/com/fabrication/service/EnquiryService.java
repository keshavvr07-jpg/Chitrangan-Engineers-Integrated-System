package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.EnquiryCreateRequest;
import com.fabrication.dto.Requests.EnquiryUpdateRequest;
import com.fabrication.dto.Views.EnquiryDetail;
import com.fabrication.dto.Views.EnquirySummary;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.entity.*;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class EnquiryService {
    public record AttachmentFile(Resource resource, String name, String contentType) {}

    private final EnquiryRepository enquiries;
    private final AppUserRepository users;
    private final ServiceItemRepository serviceRepo;
    private final QuotationRepository quotes;
    private final ProjectRepository projects;
    private final FileStorageService storage;
    private final ActivityLogService log;

    public EnquiryService(EnquiryRepository enquiries, AppUserRepository users, ServiceItemRepository serviceRepo, QuotationRepository quotes,
                          ProjectRepository projects, FileStorageService storage, ActivityLogService log) {
        this.enquiries = enquiries; this.users = users; this.serviceRepo = serviceRepo; this.quotes = quotes;
        this.projects = projects; this.storage = storage; this.log = log;
    }

    @Transactional
    public EnquiryDetail create(String email, EnquiryCreateRequest r, List<MultipartFile> files) {
        AppUser customer = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        List<Long> ids = r.serviceIds().stream().distinct().toList();
        List<ServiceItem> chosen = serviceRepo.findAllById(ids);
        if (chosen.size() != ids.size()) throw new BadRequestException("One of the selected services does not exist.");
        for (ServiceItem s : chosen) {
            if (!s.isActive() || !s.getCategory().isActive())
                throw new BadRequestException("'" + s.getName() + "' is not available for new enquiries right now.");
        }
        List<MultipartFile> real = files == null ? List.of() : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (real.size() > 3) throw new BadRequestException("You can attach up to 3 files.");

        Enquiry e = new Enquiry();
        e.setCustomer(customer);
        e.setTitle(r.title().trim());
        e.setDescription(r.description().trim());
        e.setSiteAddress(r.siteAddress().trim());
        e.setPriority(r.priority() == null ? Priority.NORMAL : r.priority());
        String snapshot = chosen.stream().map(s -> s.getCategory().getName() + ": " + s.getName()).collect(Collectors.joining("; "));
        e.setServicesSnapshot(snapshot.length() > 1000 ? snapshot.substring(0, 1000) : snapshot);
        e.getServices().addAll(chosen);
        e = enquiries.save(e);
        e.setEnquiryNo(com.fabrication.util.Numbers.enquiryNo(e.getId()));

        List<FileStorageService.StoredFile> saved = new ArrayList<>();
        try {
            for (MultipartFile f : real) {
                FileStorageService.StoredFile sf = storage.storeAttachment(f);
                saved.add(sf);
                EnquiryAttachment a = new EnquiryAttachment();
                a.setEnquiry(e);
                a.setOriginalName(sf.originalName());
                a.setStoredName(sf.storedName());
                a.setContentType(sf.contentType());
                a.setSizeBytes(sf.size());
                e.getAttachments().add(a);
            }
            enquiries.saveAndFlush(e);
        } catch (RuntimeException ex) {
            saved.forEach(s -> storage.delete(FileStorageService.ATTACHMENTS, s.storedName()));
            throw ex;
        }
        log.log(email, "ENQUIRY_CREATED", "Enquiry", e.getId(), e.getEnquiryNo() + " - " + e.getTitle());
        return detail(e, false);
    }

    @Transactional(readOnly = true)
    public List<EnquirySummary> listForCustomer(String email) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        return enquiries.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream().map(Mapper::enquirySummary).toList();
    }

    /** Another customer's enquiry looks exactly like one that does not exist (404). */
    @Transactional(readOnly = true)
    public EnquiryDetail detailForCustomer(String email, Long id) { return detail(ownEnquiry(email, id), false); }

    @Transactional(readOnly = true)
    public PageResponse<EnquirySummary> search(EnquiryStatus status, String q, int page, int size) {
        Specification<Enquiry> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                Join<Enquiry, AppUser> c = root.join("customer");
                p.add(cb.or(cb.like(cb.lower(root.get("enquiryNo")), like), cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(c.get("fullName")), like), cb.like(cb.lower(c.get("email")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.of(enquiries.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(Mapper::enquirySummary));
    }

    @Transactional(readOnly = true)
    public EnquiryDetail adminDetail(Long id) { return detail(find(id), true); }

    @Transactional
    public EnquiryDetail adminUpdate(Long id, EnquiryUpdateRequest r, String actor) {
        Enquiry e = find(id);
        EnquiryStatus cur = e.getStatus(), target = r.status();
        if (target != cur) {
            boolean manual = target == EnquiryStatus.NEW || target == EnquiryStatus.IN_REVIEW || target == EnquiryStatus.CLOSED;
            if (!manual) throw new BadRequestException("The status '" + target + "' is set automatically by the quotation and project workflow.");
            boolean locked = cur == EnquiryStatus.ACCEPTED || cur == EnquiryStatus.PROJECT_CREATED;
            if (locked && target != EnquiryStatus.CLOSED) throw new ConflictException("An accepted enquiry can only be closed.");
        }
        e.setStatus(target);
        e.setPriority(r.priority());
        e.setAdminRemarks(r.adminRemarks() == null || r.adminRemarks().isBlank() ? null : r.adminRemarks().trim());
        e.setFollowUpDate(r.followUpDate());
        log.log(actor, "ENQUIRY_UPDATED", "Enquiry", e.getId(), e.getEnquiryNo() + " status=" + target + " priority=" + r.priority());
        return detail(e, true);
    }

    @Transactional(readOnly = true)
    public AttachmentFile attachmentForCustomer(String email, Long enquiryId, Long attachmentId) {
        return file(ownEnquiry(email, enquiryId), attachmentId);
    }

    @Transactional(readOnly = true)
    public AttachmentFile attachmentForAdmin(Long enquiryId, Long attachmentId) { return file(find(enquiryId), attachmentId); }

    private AttachmentFile file(Enquiry e, Long attachmentId) {
        EnquiryAttachment a = e.getAttachments().stream().filter(x -> x.getId().equals(attachmentId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Attachment not found."));
        return new AttachmentFile(storage.load(FileStorageService.ATTACHMENTS, a.getStoredName()), a.getOriginalName(), a.getContentType());
    }

    private Enquiry ownEnquiry(String email, Long id) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        return enquiries.findByIdAndCustomerId(id, c.getId()).orElseThrow(() -> new NotFoundException("Enquiry not found."));
    }

    private Enquiry find(Long id) { return enquiries.findById(id).orElseThrow(() -> new NotFoundException("Enquiry not found.")); }

    private EnquiryDetail detail(Enquiry e, boolean admin) {
        List<Quotation> qs = admin ? quotes.findByEnquiryIdOrderByRevisionNoDesc(e.getId())
                : quotes.findByEnquiryIdAndStatusNotOrderByRevisionNoDesc(e.getId(), QuotationStatus.DRAFT);
        Project project = null;
        for (Quotation q : qs) {
            if (q.getStatus() == QuotationStatus.ACCEPTED) { project = projects.findByQuotationId(q.getId()).orElse(null); break; }
        }
        return Mapper.enquiryDetail(e, qs, admin, project);
    }
}
