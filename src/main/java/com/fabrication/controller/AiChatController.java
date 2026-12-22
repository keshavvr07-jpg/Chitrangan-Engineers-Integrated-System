package com.fabrication.controller;

import com.fabrication.dto.AiDtos.*;
import com.fabrication.service.AiChatbotService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Public & Authenticated-Customer AI Chatbot endpoints. Strictly enforces ownership and rate limits. */
@RestController
@RequestMapping("/api/public/ai")
public class AiChatController {
    private final AiChatbotService ai;

    public AiChatController(AiChatbotService ai) { this.ai = ai; }

    @GetMapping("/config")
    public PublicAiConfig config() { return ai.publicConfig(); }

    @GetMapping("/history")
    public List<ChatMessageView> history(@RequestParam(required = false) String sessionToken, Authentication auth) {
        return ai.history(sessionToken, auth);
    }

    @PostMapping("/chat")
    public ChatSendResponse send(@Valid @RequestBody ChatSendRequest req, Authentication auth, HttpServletRequest http) {
        return ai.sendMessage(req, auth, clientIp(http));
    }

    @PostMapping("/clear")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@RequestParam(required = false) String sessionToken, Authentication auth) {
        ai.clearConversation(sessionToken, auth);
    }

    @PostMapping("/messages/{id}/feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void feedback(@PathVariable Long id,
                         @RequestParam(required = false) String sessionToken,
                         @Valid @RequestBody FeedbackRequest req,
                         Authentication auth) {
        ai.submitFeedback(id, sessionToken, req, auth);
    }

    @PostMapping("/enquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public AiEnquiryResponse submitEnquiry(@Valid @RequestBody AiEnquiryRequest req, Authentication auth) {
        return ai.submitConfirmedEnquiry(req, auth);
    }

    @PostMapping("/support")
    @ResponseStatus(HttpStatus.CREATED)
    public SupportRequestView requestSupport(@Valid @RequestBody SupportHandoverRequest req, Authentication auth) {
        return ai.requestHumanSupport(req, auth);
    }

    private String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
