package com.tishicigongchang.promptfactory.llm;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class OpenAiCompatibleResponsesClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void extractsTextFromOutputTextField() {
        String response = """
                {
                  "output_text": "优化后的提示词"
                }
                """;

        assertThat(OpenAiCompatibleResponsesClient.extractOutputText(objectMapper, response)).isEqualTo("优化后的提示词");
    }

    @Test
    void extractsTextFromNestedOutputContent() {
        String response = """
                {
                  "output": [
                    {
                      "type": "message",
                      "content": [
                        {
                          "type": "output_text",
                          "text": "第一段"
                        },
                        {
                          "type": "output_text",
                          "text": "第二段"
                        }
                      ]
                    }
                  ]
                }
                """;

        assertThat(OpenAiCompatibleResponsesClient.extractOutputText(objectMapper, response))
                .isEqualTo("第一段\n第二段");
    }
}
