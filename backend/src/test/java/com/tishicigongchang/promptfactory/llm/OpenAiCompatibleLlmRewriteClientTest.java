package com.tishicigongchang.promptfactory.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.junit.jupiter.api.Test;

class OpenAiCompatibleLlmRewriteClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void failsWhenApiKeyIsMissing() {
        OpenAiCompatibleLlmRewriteClient client = new OpenAiCompatibleLlmRewriteClient(
                ProviderTarget.CLAUDE, objectMapper, "", "https://relay.example/v1", "claude-3-5-sonnet"
        );

        assertThatThrownBy(() -> client.rewritePrompt("system", "user"))
                .isInstanceOf(LlmConfigurationException.class)
                .hasMessage("app.llm.claude.api-key is required");
    }

    @Test
    void failsWhenBaseUrlIsMissing() {
        OpenAiCompatibleLlmRewriteClient client = new OpenAiCompatibleLlmRewriteClient(
                ProviderTarget.GEMINI, objectMapper, "relay-key", " ", "gemini-2.5-pro"
        );

        assertThatThrownBy(() -> client.rewritePrompt("system", "user"))
                .isInstanceOf(LlmConfigurationException.class)
                .hasMessage("app.llm.gemini.base-url is required");
    }

    @Test
    void extractsTextFromOutputTextField() {
        String response = """
                {
                  "output_text": "优化后的提示词"
                }
                """;

        assertThat(OpenAiCompatibleLlmRewriteClient.extractOutputText(objectMapper, response, "CLAUDE"))
                .isEqualTo("优化后的提示词");
    }

    @Test
    void extractsTextFromNestedOutputContent() {
        String response = """
                {
                  "output": [
                    {
                      "type": "message",
                      "content": [
                        { "type": "output_text", "text": "第一段" },
                        { "type": "output_text", "text": "第二段" }
                      ]
                    }
                  ]
                }
                """;

        assertThat(OpenAiCompatibleLlmRewriteClient.extractOutputText(objectMapper, response, "CLAUDE"))
                .isEqualTo("第一段\n第二段");
    }
}
