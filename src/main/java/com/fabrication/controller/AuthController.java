package com.fabrication.controller;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.RegisterRequest;
import com.fabrication.entity.AppUser;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class AuthController {
    private final AccountService accounts;
    private final AppUserRepository users;

    public AuthController(AccountService accounts, AppUserRepository users) { this.accounts = accounts; this.users = users; }

    /** The browser calls this before every write and sends the token back in the CSRF header. */
    @GetMapping("/api/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "parameterName", token.getParameterName(), "token", token.getToken());
    }

    @PostMapping(path = "/api/auth/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@Valid @RequestBody RegisterRequest r) {
        accounts.register(r);
        return Map.of("message", "Account created. You can now sign in.");
    }

    @PostMapping(path = "/api/auth/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> registerMultipart(@Valid @RequestPart("data") RegisterRequest r,
                                                 @RequestPart(value = "photo", required = false) MultipartFile photo) {
        accounts.register(r, photo);
        return Map.of("message", "Account created. You can now sign in.");
    }

    @GetMapping("/api/auth/me")
    public Map<String, Object> me(Authentication auth) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) {
            out.put("authenticated", false);
            return out;
        }
        AppUser u = users.findByEmailIgnoreCase(auth.getName()).orElse(null);
        if (u == null) { out.put("authenticated", false); return out; }
        out.put("authenticated", true);
        out.put("id", u.getId());
        out.put("name", u.getFullName());
        out.put("email", u.getEmail());
        out.put("role", u.getRole().name());
        out.put("hasProfilePhoto", u.getProfilePhotoName() != null && !u.getProfilePhotoName().isBlank());
        out.put("profilePhotoUrl", Mapper.avatarUrl(u));
        return out;
    }
}
