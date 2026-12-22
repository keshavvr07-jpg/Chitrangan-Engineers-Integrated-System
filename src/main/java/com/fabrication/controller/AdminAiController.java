package com.fabrication.controller;

import com.fabrication.dto.AiDtos.*;
import com.fabrication.service.AiChatbotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** Admin-only AI Chatbot Management API (/api/admin/ai/**). Never exposes secret API keys. */
@RestController
@RequestMapping("/api/admin/ai")
public class AdminAiController {
    private final AiChatbotService ai;

    public AdminAiController(AiChatbotService ai) { this.ai = ai; }

    @GetMapping("/analytics")
    public AiAnalyticsView analytics() { return ai.analytics(); }

    @GetMapping("/conversations")
    public List<ConversationSummary> conversations(@RequestParam(required = false) String q,
                                                   @RequestParam(required = false) String userType,
                                                   @RequestParam(required = false) Boolean needsSupport,
                                                   @RequestParam(required = false) Boolean unanswered) {
        return ai.listConversations(q, userType, needsSupport, unanswered);
    }

    @GetMapping("/conversations/{id}")
    public ConversationDetail conversation(@PathVariable Long id) { return ai.getConversation(id); }

    @GetMapping("/enquiries")
    public List<AiEnquiryView> enquiries() { return ai.listAiEnquiries(); }

    @GetMapping("/support")
    public List<SupportRequestView> support() { return ai.listSupportRequests(); }

    @PutMapping("/support/{id}")
    public SupportRequestView updateSupport(Principal p, @PathVariable Long id, @Valid @RequestBody SupportStatusUpdate body) {
        return ai.updateSupportStatus(id, body, p.getName());
    }

    @GetMapping("/knowledge")
    public List<KnowledgeSourceView> knowledge() { return ai.listKnowledge(); }

    @PostMapping("/knowledge")
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeSourceView createKnowledge(Principal p, @Valid @RequestBody KnowledgeSourceRequest body) {
        return ai.saveKnowledge(null, body, p.getName());
    }

    @PutMapping("/knowledge/{id}")
    public KnowledgeSourceView updateKnowledge(Principal p, @PathVariable Long id, @Valid @RequestBody KnowledgeSourceRequest body) {
        return ai.saveKnowledge(id, body, p.getName());
    }

    @DeleteMapping("/knowledge/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteKnowledge(Principal p, @PathVariable Long id) { ai.deleteKnowledge(id, p.getName()); }

    @GetMapping("/config")
    public AdminAiConfigView config() { return ai.adminConfig(); }

    @PutMapping("/config")
    public AdminAiConfigView saveConfig(Principal p, @Valid @RequestBody AdminAiConfigRequest body) {
        return ai.saveAdminConfig(body, p.getName());
    }
}
