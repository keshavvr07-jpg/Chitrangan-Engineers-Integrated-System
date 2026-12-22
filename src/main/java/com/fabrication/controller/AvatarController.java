package com.fabrication.controller;

import com.fabrication.service.AccountService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

/** Serves authenticated profile photos with safe fallback to the default SVG avatar. */
@RestController
@RequestMapping("/api/media/avatars")
public class AvatarController {
    private final AccountService accounts;

    public AvatarController(AccountService accounts) { this.accounts = accounts; }

    @GetMapping("/{userId}")
    public ResponseEntity<Resource> avatar(Principal p, @PathVariable Long userId) {
        AccountService.AvatarPayload payload = accounts.loadAvatar(userId, p.getName());
        if (payload == null) {
            Resource fallback = new ClassPathResource("static/images/default-avatar.svg");
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("image/svg+xml"))
                    .cacheControl(CacheControl.noCache())
                    .body(fallback);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .cacheControl(CacheControl.noCache())
                .body(payload.resource());
    }
}
