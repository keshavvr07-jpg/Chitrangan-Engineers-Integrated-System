package com.fabrication.service;

import com.fabrication.dto.ExtendedViews.NotificationView;
import com.fabrication.entity.AppUser;
import com.fabrication.entity.Notification;
import com.fabrication.entity.NotificationType;
import com.fabrication.entity.Role;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final AppUserRepository users;

    public NotificationService(NotificationRepository repo, AppUserRepository users) {
        this.repo = repo;
        this.users = users;
    }

    @Transactional
    public void notifyUser(AppUser recipient, NotificationType type, String title, String message, String link) {
        if (recipient == null) return;
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(type == null ? NotificationType.GENERAL : type);
        n.setTitle(truncate(title, 160));
        n.setMessage(truncate(message, 600));
        n.setLink(link);
        repo.save(n);
    }

    @Transactional
    public void notifyAdmins(NotificationType type, String title, String message, String link) {
        for (AppUser admin : users.findByRoleAndEnabledTrueOrderByFullNameAsc(Role.ADMIN)) {
            notifyUser(admin, type, title, message, link);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationView> listForUser(String email, int limit) {
        AppUser u = byEmail(email);
        return repo.findByRecipientIdOrderByCreatedAtDesc(u.getId(), PageRequest.of(0, Math.min(Math.max(limit, 1), 100)))
                .stream().map(NotificationService::toView).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(String email) {
        AppUser u = byEmail(email);
        return repo.countByRecipientIdAndReadFlagFalse(u.getId());
    }

    @Transactional
    public NotificationView markRead(String email, Long id) {
        AppUser u = byEmail(email);
        Notification n = repo.findByIdAndRecipientId(id, u.getId())
                .orElseThrow(() -> new NotFoundException("Notification not found."));
        n.setReadFlag(true);
        return toView(n);
    }

    @Transactional
    public void markAllRead(String email) {
        AppUser u = byEmail(email);
        List<Notification> unread = repo.findByRecipientIdAndReadFlagFalse(u.getId());
        unread.forEach(n -> n.setReadFlag(true));
    }

    private AppUser byEmail(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
    }

    private static NotificationView toView(Notification n) {
        return new NotificationView(n.getId(), n.getType().name(), n.getTitle(), n.getMessage(),
                n.getLink(), n.isReadFlag(), n.getCreatedAt());
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
