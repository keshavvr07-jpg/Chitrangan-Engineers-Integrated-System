package com.fabrication.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Real AI Provider Client supporting Google Gemini REST API and OpenAI-compatible Chat Completions API.
 * All secrets are read exclusively from environment variables / Spring properties.
 * Never logs or exposes API keys in responses or exceptions.
 */
@Service
public class AiProviderClient {
    private static final Logger log = LoggerFactory.getLogger(AiProviderClient.class);

    public record AiTurn(String role, String text) {}
    public record AiCompletion(
            boolean success,
            String text,
            String provider,
            String model,
            int promptTokens,
            int completionTokens,
            BigDecimal estimatedCostUsd,
            long latencyMs,
            String errorType) {}

    private final ObjectMapper mapper;
    private final String provider;
    private final String apiKey;
    private final String defaultModel;
    private final String baseUrl;
    private final int timeoutSeconds;
    private final int maxTokens;
    private final double temperature;
    private final BigDecimal inputCostPer1k;
    private final BigDecimal outputCostPer1k;
    private final HttpClient http;

    public AiProviderClient(
            ObjectMapper mapper,
            @Value("${app.ai.provider:gemini}") String provider,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.model:gemini-2.0-flash}") String defaultModel,
            @Value("${app.ai.base-url:}") String baseUrl,
            @Value("${app.ai.timeout-seconds:25}") int timeoutSeconds,
            @Value("${app.ai.max-tokens:900}") int maxTokens,
            @Value("${app.ai.temperature:0.3}") double temperature,
            @Value("${app.ai.input-cost-per-1k:0.0001}") BigDecimal inputCostPer1k,
            @Value("${app.ai.output-cost-per-1k:0.0004}") BigDecimal outputCostPer1k) {
        this.mapper = mapper;
        this.provider = provider == null ? "gemini" : provider.trim().toLowerCase(Locale.ROOT);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.defaultModel = defaultModel == null || defaultModel.isBlank() ? "gemini-2.0-flash" : defaultModel.trim();
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.timeoutSeconds = Math.max(5, Math.min(timeoutSeconds, 60));
        this.maxTokens = Math.max(128, Math.min(maxTokens, 4096));
        this.temperature = Math.max(0.0, Math.min(temperature, 1.0));
        this.inputCostPer1k = inputCostPer1k == null ? BigDecimal.ZERO : inputCostPer1k;
        this.outputCostPer1k = outputCostPer1k == null ? BigDecimal.ZERO : outputCostPer1k;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(10, this.timeoutSeconds)))
                .build();
    }

    public boolean isConfigured() { return !apiKey.isEmpty(); }
    public String getProvider() { return provider; }
    public String getDefaultModel() { return defaultModel; }

    public AiCompletion generate(String systemPrompt, List<AiTurn> history, String userMessage, String modelOverride) {
        long start = System.currentTimeMillis();
        String model = modelOverride != null && !modelOverride.isBlank() ? modelOverride.trim() : defaultModel;
        if (!isConfigured()) {
            return new AiCompletion(false, null, provider, model, 0, 0, BigDecimal.ZERO, 0, "NOT_CONFIGURED");
        }
        try {
            if ("openai".equals(provider) || "openai-compatible".equals(provider)) {
                return callOpenAi(systemPrompt, history, userMessage, model, start);
            }
            return callGemini(systemPrompt, history, userMessage, model, start);
        } catch (java.net.http.HttpTimeoutException ex) {
            log.warn("AI provider timeout after {}s (provider={})", timeoutSeconds, provider);
            return new AiCompletion(false, null, provider, model, 0, 0, BigDecimal.ZERO, System.currentTimeMillis() - start, "TIMEOUT");
        } catch (Exception ex) {
            log.warn("AI provider call failed (provider={}, type={})", provider, ex.getClass().getSimpleName());
            return new AiCompletion(false, null, provider, model, 0, 0, BigDecimal.ZERO, System.currentTimeMillis() - start, "ERROR");
        }
    }

    private AiCompletion callGemini(String systemPrompt, List<AiTurn> history, String userMessage, String model, long start) throws Exception {
        String root = baseUrl.isEmpty() ? "https://generativelanguage.googleapis.com" : baseUrl;
        String url = root + "/v1beta/models/" + model + ":generateContent";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));

        List<Map<String, Object>> contents = new ArrayList<>();
        for (AiTurn t : history) {
            String role = "USER".equalsIgnoreCase(t.role()) ? "user" : "model";
            contents.add(Map.of("role", role, "parts", List.of(Map.of("text", t.text()))));
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", userMessage))));
        body.put("contents", contents);
        body.put("generationConfig", Map.of("maxOutputTokens", maxTokens, "temperature", temperature));

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        long latency = System.currentTimeMillis() - start;
        if (res.statusCode() == 429) {
            return new AiCompletion(false, null, "gemini", model, 0, 0, BigDecimal.ZERO, latency, "RATE_LIMIT");
        }
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            log.warn("Gemini API returned HTTP {}", res.statusCode());
            return new AiCompletion(false, null, "gemini", model, 0, 0, BigDecimal.ZERO, latency, "HTTP_" + res.statusCode());
        }

        JsonNode json = mapper.readTree(res.body());
        String text = json.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        int pTok = json.path("usageMetadata").path("promptTokenCount").asInt(0);
        int cTok = json.path("usageMetadata").path("candidatesTokenCount").asInt(0);
        if (text.isBlank()) {
            return new AiCompletion(false, null, "gemini", model, pTok, cTok, cost(pTok, cTok), latency, "EMPTY_RESPONSE");
        }
        return new AiCompletion(true, text.trim(), "gemini", model, pTok, cTok, cost(pTok, cTok), latency, null);
    }

    private AiCompletion callOpenAi(String systemPrompt, List<AiTurn> history, String userMessage, String model, long start) throws Exception {
        String root = baseUrl.isEmpty() ? "https://api.openai.com" : baseUrl;
        String url = root + "/v1/chat/completions";

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        for (AiTurn t : history) {
            String role = "USER".equalsIgnoreCase(t.role()) ? "user" : "assistant";
            messages.add(Map.of("role", role, "content", t.text()));
        }
        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("max_tokens", maxTokens);
        body.put("temperature", temperature);

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        long latency = System.currentTimeMillis() - start;
        if (res.statusCode() == 429) {
            return new AiCompletion(false, null, "openai", model, 0, 0, BigDecimal.ZERO, latency, "RATE_LIMIT");
        }
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            log.warn("OpenAI API returned HTTP {}", res.statusCode());
            return new AiCompletion(false, null, "openai", model, 0, 0, BigDecimal.ZERO, latency, "HTTP_" + res.statusCode());
        }

        JsonNode json = mapper.readTree(res.body());
        String text = json.path("choices").path(0).path("message").path("content").asText("");
        int pTok = json.path("usage").path("prompt_tokens").asInt(0);
        int cTok = json.path("usage").path("completion_tokens").asInt(0);
        if (text.isBlank()) {
            return new AiCompletion(false, null, "openai", model, pTok, cTok, cost(pTok, cTok), latency, "EMPTY_RESPONSE");
        }
        return new AiCompletion(true, text.trim(), "openai", model, pTok, cTok, cost(pTok, cTok), latency, null);
    }

    private BigDecimal cost(int promptTokens, int completionTokens) {
        BigDecimal inCost = inputCostPer1k.multiply(BigDecimal.valueOf(promptTokens))
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        BigDecimal outCost = outputCostPer1k.multiply(BigDecimal.valueOf(completionTokens))
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        return inCost.add(outCost);
    }
}
