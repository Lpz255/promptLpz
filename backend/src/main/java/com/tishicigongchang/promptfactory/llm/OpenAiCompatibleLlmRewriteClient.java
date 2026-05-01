package com.tishicigongchang.promptfactory.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

public class OpenAiCompatibleLlmRewriteClient implements LlmRewriteClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(40);

    private final ProviderTarget provider;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String baseUrl;
    private final String model;

    public OpenAiCompatibleLlmRewriteClient(
            ProviderTarget provider,
            ObjectMapper objectMapper,
            String apiKey,
            String baseUrl,
            String model
    ) {
        this.provider = provider;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
    }

    @Override
    public ProviderTarget provider() {
        return provider;
    }

    @Override
    public String rewritePrompt(String systemPrompt, String userPrompt) {
        String prefix = propertyPrefix();
        String resolvedApiKey = requireValue(apiKey, prefix + ".api-key");
        String resolvedBaseUrl = normalizeBaseUrl(requireValue(baseUrl, prefix + ".base-url"));
        String resolvedModel = requireValue(model, prefix + ".model");

        Map<String, Object> requestBody = Map.of(
                "model", resolvedModel,
                "instructions", systemPrompt,
                "input", userPrompt,
                "max_output_tokens", 900
        );

        String responseBody;
        try {
            responseBody = WebClient.builder()
                    .baseUrl(resolvedBaseUrl)
                    .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + resolvedApiKey)
                    .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .build()
                    .post()
                    .uri("/responses")
                    .bodyValue(requestBody)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                            .defaultIfEmpty("")
                            .map(body -> new LlmRequestException(
                                    "OpenAI-compatible request failed for " + provider.name()
                                            + ": " + response.statusCode()
                                            + (body.isBlank() ? "" : " - " + body)
                            )))
                    .bodyToMono(String.class)
                    .block(REQUEST_TIMEOUT);
        } catch (LlmRequestException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new LlmRequestException(
                    "OpenAI-compatible request failed for " + provider.name() + ": " + ex.getMessage(), ex);
        }

        if (responseBody == null || responseBody.isBlank()) {
            throw new LlmRequestException("OpenAI-compatible response was empty for " + provider.name());
        }

        return extractOutputText(objectMapper, responseBody, provider.name()).trim();
    }

    static String extractOutputText(ObjectMapper objectMapper, String responseBody, String providerName) {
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
                        if (!"output_text".equals(contentItem.path("type").asText())) {
                            continue;
                        }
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

            throw new LlmRequestException("OpenAI-compatible response did not contain output text for " + providerName);
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmRequestException("Failed to parse OpenAI-compatible response for " + providerName);
        }
    }

    private String propertyPrefix() {
        return switch (provider) {
            case CLAUDE -> "app.llm.claude";
            case GPT -> "app.llm.gpt";
            case GEMINI -> "app.llm.gemini";
            case CODEX -> "app.llm.codex";
        };
    }

    private static String requireValue(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new LlmConfigurationException(propertyName + " is required");
        }
        return value.trim();
    }

    private static String normalizeBaseUrl(String baseUrl) {
        String normalized = baseUrl.replaceAll("/+$", "");
        return normalized.endsWith("/v1") ? normalized : normalized + "/v1";
    }
}
