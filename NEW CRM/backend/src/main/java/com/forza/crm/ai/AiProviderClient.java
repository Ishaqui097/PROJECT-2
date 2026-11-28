package com.forza.crm.ai;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AiProviderClient {
    private static final Logger log = LoggerFactory.getLogger(AiProviderClient.class);

    private final ObjectMapper mapper;
    private final HttpClient httpClient;
    private final String provider;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;

    public AiProviderClient(
        ObjectMapper mapper,
        @Value("${app.ai.provider:gemini}") String provider,
        @Value("${app.ai.api-key:}") String apiKey,
        @Value("${app.ai.model:gemini-2.5-flash}") String model,
        @Value("${app.ai.timeout-seconds:20}") int timeoutSeconds
    ) {
        this.mapper = mapper;
        this.provider = provider == null || provider.isBlank() ? "gemini" : provider.trim().toLowerCase();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.isBlank() ? "gemini-2.5-flash" : model.trim();
        this.timeoutSeconds = Math.max(5, timeoutSeconds);
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(this.timeoutSeconds)).build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public String generate(String systemPrompt, String userPrompt) {
        if (!isConfigured()) {
            throw new IllegalStateException("AI provider API key is not configured.");
        }
        try {
            if ("openai".equals(provider)) {
                return callOpenAi(systemPrompt, userPrompt);
            }
            return callGemini(systemPrompt, userPrompt);
        } catch (Exception ex) {
            log.warn("AI provider ({}) call failed: {}", provider, ex.getMessage());
            throw new IllegalStateException("AI provider request failed: " + ex.getMessage(), ex);
        }
    }

    private String callGemini(String systemPrompt, String userPrompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;
        Map<String, Object> body = Map.of(
            "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
            "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt))))
        );
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(timeoutSeconds))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
            .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        JsonNode root = mapper.readTree(response.body());
        return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("").trim();
    }

    private String callOpenAi(String systemPrompt, String userPrompt) throws Exception {
        Map<String, Object> body = Map.of(
            "model", model,
            "messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
            )
        );
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/chat/completions"))
            .timeout(Duration.ofSeconds(timeoutSeconds))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
            .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        JsonNode root = mapper.readTree(response.body());
        return root.path("choices").path(0).path("message").path("content").asText("").trim();
    }
}
