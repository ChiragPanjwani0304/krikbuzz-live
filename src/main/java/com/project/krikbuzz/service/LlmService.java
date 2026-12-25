package com.project.krikbuzz.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class LlmService {

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json;

    @Value("${GROQ_API_KEY:}")
    private String apiKey;

    @Value("${GROQ_MODEL:openai/gpt-oss-20b}")
    private String model;

    public LlmService(ObjectMapper json) {
        this.json = json;
    }

    public Optional<String> ask(String system, String user) {
        if (apiKey.isBlank()) return Optional.empty();
        try {
            String body = json.writeValueAsString(Map.of(
                    "model", model,
                    "reasoning_effort", "low",
                    "max_completion_tokens", 400,
                    "messages", List.of(
                            Map.of("role", "system", "content", system),
                            Map.of("role", "user", "content", user))));
            HttpRequest request = HttpRequest
                    .newBuilder(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return Optional.empty();
            String text = json.readTree(response.body())
                    .path("choices").path(0).path("message").path("content").asString("");
            return text.isBlank() ? Optional.empty() : Optional.of(text.trim());
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}