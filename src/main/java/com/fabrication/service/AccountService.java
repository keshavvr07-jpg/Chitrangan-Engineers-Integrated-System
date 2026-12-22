package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.*;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.dto.Views.UserView;
import com.fabrication.entity.AppUser;
import com.fabrication.entity.Role;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.EnquiryRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AccountService {
    public record AvatarPayload(Resource resource, String contentType) {}

    private final AppUserRepository users;
    private final EnquiryRepository enquiries;
    private final PasswordEncoder encoder;
    private final FileStorageService files;
    private final ActivityLogService log;

    public AccountService(AppUserRepository users, EnquiryRepository enquiries, PasswordEncoder encoder,
                          FileStorageService files, ActivityLogService log) {
        this.users = users; this.enquiries = enquiries; this.encoder = encoder; this.files = files; this.log = log;
    }

    @Transactional
    public UserView register(RegisterRequest r) { return register(r, null); }

    @Transactional
    public UserView register(RegisterRequest r, MultipartFile photo) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account with this email already exists. Try signing in.");
        String storedPhoto = null;
        if (photo != null && !photo.isEmpty()) {
            storedPhoto = files.storeAvatar(photo).storedName();
        }
        AppUser u = new AppUser();
        u.setFullName(r.fullName().trim());
        u.setEmail(email);
        u.setPhone(r.phone().trim());
        u.setCompanyName(blankToNull(r.companyName()));
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(Role.CUSTOMER);
        u.setProfilePhotoName(storedPhoto);
        u = users.save(u);
        log.log(email, "CUSTOMER_REGISTERED", "User", u.getId(), u.getFullName());
        return Mapper.user(u);
    }

    @Transactional(readOnly = true)
    public UserView profile(String email) { return Mapper.user(byEmail(email)); }

    @Transactional
    public UserView updateProfile(String email, ProfileRequest r) {
        AppUser u = byEmail(email);
        u.setFullName(r.fullName().trim());
        u.setPhone(r.phone().trim());
        u.setCompanyName(blankToNull(r.companyName()));
        u.setAddress(blankToNull(r.address()));
        return Mapper.user(u);
    }

    @Transactional
    public void changePassword(String email, PasswordRequest r) {
        AppUser u = byEmail(email);
        if (!encoder.matches(r.currentPassword(), u.getPasswordHash())) throw new BadRequestException("Your current password is not correct.");
        u.setPasswordHash(encoder.encode(r.newPassword()));
        log.log(email, "PASSWORD_CHANGED", "User", u.getId(), null);
    }

    @Transactional
    public UserView uploadOwnProfilePhoto(String email, MultipartFile file) {
        AppUser u = byEmail(email);
        return saveAvatar(u, file, email);
    }

    @Transactional
    public UserView removeOwnProfilePhoto(String email) {
        AppUser u = byEmail(email);
        return deleteAvatar(u, email);
    }

    @Transactional
    public UserView uploadUserProfilePhoto(Long userId, MultipartFile file, String actor) {
        AppUser u = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        return saveAvatar(u, file, actor);
    }

    @Transactional
    public UserView removeUserProfilePhoto(Long userId, String actor) {
        AppUser u = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        return deleteAvatar(u, actor);
    }

    @Transactional(readOnly = true)
    public AvatarPayload loadAvatar(Long targetUserId, String requesterEmail) {
        AppUser requester = byEmail(requesterEmail);
        AppUser target = users.findById(targetUserId).orElseThrow(() -> new NotFoundException("User not found."));
        boolean allowed = requester.getRole() == Role.ADMIN
                || requester.getId().equals(target.getId())
                || (requester.getRole() == Role.EMPLOYEE && target.getRole() == Role.EMPLOYEE);
        if (!allowed) throw new NotFoundException("Profile photo not found.");
        Resource res = files.loadOptional(FileStorageService.AVATARS, target.getProfilePhotoName());
        if (res == null) return null;
        return new AvatarPayload(res, files.contentTypeFor(target.getProfilePhotoName()));
    }

    private UserView saveAvatar(AppUser u, MultipartFile file, String actor) {
        FileStorageService.StoredFile stored = files.storeAvatar(file);
        String old = u.getProfilePhotoName();
        u.setProfilePhotoName(stored.storedName());
        users.save(u);
        if (old != null && !old.isBlank()) files.delete(FileStorageService.AVATARS, old);
        log.log(actor, "PROFILE_PHOTO_UPDATED", "User", u.getId(), u.getEmail());
        return Mapper.user(u);
    }

    private UserView deleteAvatar(AppUser u, String actor) {
        String old = u.getProfilePhotoName();
        u.setProfilePhotoName(null);
        users.save(u);
        if (old != null && !old.isBlank()) files.delete(FileStorageService.AVATARS, old);
        log.log(actor, "PROFILE_PHOTO_REMOVED", "User", u.getId(), u.getEmail());
        return Mapper.user(u);
    }

    // ---- admin: customers ----

    @Transactional(readOnly = true)
    public PageResponse<UserView> customers(String q, int page, int size) {
        return usersByRole(Role.CUSTOMER, q, page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserView> usersByRole(Role role, String q, int page, int size) {
        Specification<AppUser> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("role"), role));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), like),
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(root.get("phone")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("companyName"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("department"), "")), like)
                ));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<AppUser> res = users.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.of(res.map(Mapper::user));
    }

    @Transactional(readOnly = true)
    public UserView customer(Long id) { return Mapper.user(customerEntity(id)); }

    @Transactional
    public UserView updateCustomer(Long id, CustomerUpdateRequest r, String actor) {
        AppUser u = customerEntity(id);
        u.setFullName(r.fullName().trim());
        u.setPhone(r.phone().trim());
        u.setCompanyName(blankToNull(r.companyName()));
        u.setAddress(blankToNull(r.address()));
        u.setEnabled(r.enabled());
        log.log(actor, "CUSTOMER_UPDATED", "User", u.getId(), u.getEmail() + (u.isEnabled() ? "" : " (disabled)"));
        return Mapper.user(u);
    }

    @Transactional
    public void deleteCustomer(Long id, String actor) {
        AppUser u = customerEntity(id);
        if (enquiries.countByCustomerId(id) > 0)
            throw new ConflictException("This customer has enquiries on record and cannot be deleted. Disable the account instead.");
        String old = u.getProfilePhotoName();
        users.delete(u);
        if (old != null) files.delete(FileStorageService.AVATARS, old);
        log.log(actor, "CUSTOMER_DELETED", "User", id, u.getEmail());
    }

    private AppUser customerEntity(Long id) {
        AppUser u = users.findById(id).orElseThrow(() -> new NotFoundException("Customer not found."));
        if (u.getRole() != Role.CUSTOMER) throw new NotFoundException("Customer not found.");
        return u;
    }

    private AppUser byEmail(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
