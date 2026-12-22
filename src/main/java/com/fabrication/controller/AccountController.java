package com.fabrication.controller;

import com.fabrication.dto.ExtendedViews.NotificationView;
import com.fabrication.dto.Requests.PasswordRequest;
import com.fabrication.dto.Requests.ProfileRequest;
import com.fabrication.dto.Views.UserView;
import com.fabrication.service.AccountService;
import com.fabrication.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private final AccountService accounts;
    private final NotificationService notifications;

    public AccountController(AccountService accounts, NotificationService notifications) {
        this.accounts = accounts;
        this.notifications = notifications;
    }

    @GetMapping("/profile") public UserView profile(Principal p) { return accounts.profile(p.getName()); }

    @PutMapping("/profile") public UserView update(Principal p, @Valid @RequestBody ProfileRequest r) { return accounts.updateProfile(p.getName(), r); }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(Principal p, @Valid @RequestBody PasswordRequest r) { accounts.changePassword(p.getName(), r); }

    @PostMapping(path = "/profile-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserView uploadPhoto(Principal p, @RequestParam("photo") MultipartFile photo) {
        return accounts.uploadOwnProfilePhoto(p.getName(), photo);
    }

    @DeleteMapping("/profile-photo")
    public UserView removePhoto(Principal p) {
        return accounts.removeOwnProfilePhoto(p.getName());
    }

    @GetMapping("/notifications")
    public List<NotificationView> notifications(Principal p, @RequestParam(defaultValue = "30") int limit) {
        return notifications.listForUser(p.getName(), limit);
    }

    @GetMapping("/notifications/unread-count")
    public Map<String, Long> unreadCount(Principal p) {
        return Map.of("unread", notifications.unreadCount(p.getName()));
    }

    @PostMapping("/notifications/{id}/read")
    public NotificationView markRead(Principal p, @PathVariable Long id) {
        return notifications.markRead(p.getName(), id);
    }

    @PostMapping("/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(Principal p) {
        notifications.markAllRead(p.getName());
    }
}
