package com.fabrication.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** DTOs for the Advanced AI Chatbot (public widget + authenticated customer + admin management). */
public final class AiDtos {
    private AiDtos() {}

    public record SourceRef(String title, String category, String url) {}

    public record PublicAiConfig(
            boolean enabled,
            String welcomeMessage,
            List<String> supportedLanguages,
            List<String> suggestedQuestions,
            boolean liveAiConfigured,
            boolean humanSupportAvailable,
            String humanSupportHours,
            String contactPhone,
            String contactEmail,
            String whatsapp,
            String companyName) {}

    public record ChatSendRequest(
            @Size(max = 80) String sessionToken,
            @NotBlank @Size(max = 2000) String message,
            @Size(max = 10) String language) {}

    public record ChatMessageView(
            Long id,
            String sender,
            String content,
            String language,
            List<SourceRef> sources,
            String provider,
            String model,
            int promptTokens,
            int completionTokens,
            BigDecimal estimatedCostUsd,
            long latencyMs,
            String feedback,
            boolean unanswered,
            LocalDateTime createdAt) {}

    public record ChatSendResponse(
            String sessionToken,
            Long conversationId,
            String language,
            boolean fallbackUsed,
            boolean suggestHumanSupport,
            boolean suggestEnquiry,
            ChatMessageView assistantMessage,
            List<String> quickActions) {}

    public record FeedbackRequest(
            @NotBlank @Pattern(regexp = "UP|DOWN") String rating,
            @Size(max = 300) String note) {}

    public record AiEnquiryRequest(
            @Size(max = 80) String sessionToken,
            @NotBlank @Size(max = 120) String customerName,
            @Size(max = 150) String companyName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 30) String phone,
            @NotBlank @Size(max = 200) String serviceName,
            @NotBlank @Size(max = 2000) String description,
            @Size(max = 1500) String additionalRequirements,
            boolean confirmed) {}

    public record AiEnquiryResponse(Long submissionId, String linkedEnquiryNo, String message) {}

    public record SupportHandoverRequest(
            @Size(max = 80) String sessionToken,
            @NotBlank @Size(max = 120) String customerName,
            @Size(max = 150) String companyName,
            @Email @Size(max = 150) String email,
            @Size(max = 30) String phone,
            @Size(max = 20) String preferredLanguage,
            @NotBlank @Size(max = 2000) String message) {}

    public record KnowledgeSourceView(Long id, String title, String category, String content,
                                      String sourceUrl, boolean active, String updatedBy, LocalDateTime updatedAt) {}

    public record KnowledgeSourceRequest(
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 60) String category,
            @NotBlank @Size(max = 6000) String content,
            @Size(max = 300) String sourceUrl,
            boolean active) {}

    public record SupportRequestView(Long id, Long conversationId, String customerName, String companyName,
                                     String email, String phone, String preferredLanguage, String message,
                                     String contextSummary, String status, String adminNotes, String handledBy,
                                     LocalDateTime createdAt, LocalDateTime resolvedAt) {}

    public record SupportStatusUpdate(@NotBlank @Pattern(regexp = "OPEN|IN_PROGRESS|RESOLVED") String status,
                                      @Size(max = 1000) String adminNotes) {}

    public record ConversationSummary(Long id, String title, String userType, String userName, String userEmail,
                                      String language, int messageCount, boolean needsHumanSupport,
                                      boolean flaggedUnanswered, LocalDateTime lastMessageAt, LocalDateTime createdAt) {}

    public record ConversationDetail(ConversationSummary summary, List<ChatMessageView> messages) {}

    public record AiEnquiryView(Long id, Long conversationId, String linkedEnquiryNo, String customerName,
                                String companyName, String email, String phone, String serviceName,
                                String description, String additionalRequirements, String status,
                                LocalDateTime createdAt) {}

    public record AiAnalyticsView(
            long totalConversations,
            long dailyConversations,
            long monthlyConversations,
            long uniqueUsers,
            double avgMessagesPerConversation,
            long unansweredMessages,
            long openSupportRequests,
            long totalEnquiriesCollected,
            long positiveFeedback,
            long negativeFeedback,
            Double satisfactionPercent,
            long totalPromptTokens,
            long totalCompletionTokens,
            BigDecimal estimatedTotalCostUsd,
            boolean liveAiConfigured,
            String activeProvider,
            String activeModel,
            List<Map<String, Object>> topQuestions,
            List<Map<String, Object>> topServices) {}

    public record AdminAiConfigView(
            boolean enabled,
            String welcomeMessage,
            String supportedLanguages,
            String modelOverride,
            String behaviorInstructions,
            boolean humanSupportAvailable,
            String humanSupportHours,
            int rateLimitPerMinute,
            int retentionDays,
            String envProvider,
            String envModel,
            boolean apiKeyConfigured) {}

    public record AdminAiConfigRequest(
            boolean enabled,
            @NotBlank @Size(max = 500) String welcomeMessage,
            @NotBlank @Size(max = 60) String supportedLanguages,
            @Size(max = 80) String modelOverride,
            @Size(max = 1500) String behaviorInstructions,
            boolean humanSupportAvailable,
            @Size(max = 150) String humanSupportHours,
            @Min(3) @Max(120) int rateLimitPerMinute,
            @Min(7) @Max(365) int retentionDays) {}
}
