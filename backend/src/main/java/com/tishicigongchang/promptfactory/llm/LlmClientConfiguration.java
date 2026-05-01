package com.tishicigongchang.promptfactory.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LlmClientConfiguration {

    @Bean
    LlmRewriteClient claudeRewriteClient(
            ObjectMapper objectMapper,
            @Value("${app.llm.claude.api-key:}") String apiKey,
            @Value("${app.llm.claude.base-url:}") String baseUrl,
            @Value("${app.llm.claude.model:claude-3-5-sonnet-20241022}") String model
    ) {
        return new OpenAiCompatibleLlmRewriteClient(ProviderTarget.CLAUDE, objectMapper, apiKey, baseUrl, model);
    }

    @Bean
    LlmRewriteClient gptRewriteClient(
            ObjectMapper objectMapper,
            @Value("${app.llm.gpt.api-key:}") String apiKey,
            @Value("${app.llm.gpt.base-url:}") String baseUrl,
            @Value("${app.llm.gpt.model:gpt-5.4}") String model
    ) {
        return new OpenAiCompatibleLlmRewriteClient(ProviderTarget.GPT, objectMapper, apiKey, baseUrl, model);
    }

    @Bean
    LlmRewriteClient geminiRewriteClient(
            ObjectMapper objectMapper,
            @Value("${app.llm.gemini.api-key:}") String apiKey,
            @Value("${app.llm.gemini.base-url:}") String baseUrl,
            @Value("${app.llm.gemini.model:gemini-2.5-pro}") String model
    ) {
        return new OpenAiCompatibleLlmRewriteClient(ProviderTarget.GEMINI, objectMapper, apiKey, baseUrl, model);
    }

    @Bean
    LlmRewriteClient codexRewriteClient(
            ObjectMapper objectMapper,
            @Value("${app.llm.codex.api-key:}") String apiKey,
            @Value("${app.llm.codex.base-url:}") String baseUrl,
            @Value("${app.llm.codex.model:gpt-5.4}") String model
    ) {
        return new OpenAiCompatibleLlmRewriteClient(ProviderTarget.CODEX, objectMapper, apiKey, baseUrl, model);
    }
}
