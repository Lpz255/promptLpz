package com.tishicigongchang.promptfactory.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@Profile("!test")
public class OpenAiCompatibleResponsesClient {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String model;
    private final Duration timeout;

    public OpenAiCompatibleResponsesClient(
            ObjectMapper objectMapper,
            @Value("${app.llm.gpt.api-key}") String apiKey,
            @Value("${app.llm.gpt.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${app.llm.gpt.model:gpt-4.1}") String model
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("app.llm.gpt.api-key is required");
        }

        this.objectMapper = objectMapper;
        this.model = model;
        this.timeout = Duration.ofSeconds(60);
        this.webClient = WebClient.builder()
                .baseUrl(normalizeBaseUrl(baseUrl))
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public String rewritePrompt(String systemPrompt, String userPrompt) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "input", List.of(
                        Map.of(
                                "role", "system",
                                "content", List.of(Map.of(
                                        "type", "text",
                                        "text", systemPrompt
                                ))
                        ),
                        Map.of(
                                "role", "user",
                                "content", List.of(Map.of(
                                        "type", "text",
                                        "text", userPrompt
                                ))
                        )
                ),
                "temperature", 0.2,
                "max_output_tokens", 2048
        );

        String responseBody = webClient.post()
                .uri("/responses")
                .bodyValue(requestBody)
                .retrieve()
                .onStatus(HttpStatusCode::isError, clientResponse -> clientResponse.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(errorBody -> new IllegalStateException(
                                "OpenAI-compatible request failed: " + clientResponse.statusCode()
                                        + (errorBody.isBlank() ? "" : " - " + errorBody)
                        )))
                .bodyToMono(String.class)
                .block(timeout);

        if (responseBody == null || responseBody.isBlank()) {
            throw new IllegalStateException("OpenAI-compatible response was empty");
        }

        return extractOutputText(objectMapper, responseBody).trim();
    }

    static String extractOutputText(ObjectMapper objectMapper, String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            JsonNode directOutput = root.path("output_text");
            if (directOutput.isTextual() && !directOutput.asText().isBlank()) {
                return directOutput.asText();
            }

            JsonNode output = root.path("output");
            if (output.isArray()) {
                StringBuilder builder = new StringBuilder();
                for (JsonNode outputItem : output) {
                    JsonNode content = outputItem.path("content");
                    if (!content.isArray()) {
                        continue;
                    }
                    for (JsonNode contentItem : content) {
                        JsonNode text = contentItem.path("text");
                        if (text.isTextual() && !text.asText().isBlank()) {
                            if (!builder.isEmpty()) {
                                builder.append('\n');
                            }
                            builder.append(text.asText());
                        }
                    }
                }

                String extracted = builder.toString().trim();
                if (!extracted.isBlank()) {
                    return extracted;
                }
            }

            throw new IllegalStateException("OpenAI-compatible response did not contain output text");
        } catch (Exception ex) {
            if (ex instanceof IllegalStateException illegalStateException) {
                throw illegalStateException;
            }
            throw new IllegalStateException("Failed to parse OpenAI-compatible response", ex);
        }
    }

    private static String normalizeBaseUrl(String baseUrl) {
        String normalized = baseUrl == null ? "" : baseUrl.trim();
        if (normalized.isBlank()) {
            return "https://api.openai.com/v1";
        }
        normalized = normalized.replaceAll("/+$", "");
        return normalized.endsWith("/v1") ? normalized : normalized + "/v1";
    }
}
