# Provider-backed Optimization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make `/api/optimize` call the selected real provider through an OpenAI-compatible relay using backend-managed per-provider config, and fail explicitly when config or upstream calls are invalid.

**Architecture:** Keep the existing optimize request shape and provider prompt-adaptation logic, but replace the GPT-only remote rewrite path with a provider-agnostic client seam. Because the user’s relay is OpenAI-compatible for Claude, GPT, and Gemini, use one reusable OpenAI-compatible client implementation instantiated three times with separate `claude/gpt/gemini` config, then route by `targetProvider` in `DefaultPromptRewriter`.

**Tech Stack:** Spring Boot 3.3, WebClient, MyBatis, JUnit 5, Mockito, MockMvc, Vue 3 frontend unchanged.

---

> **Repository note:** This directory is not a git repository right now. Replace commit steps with manual checkpoints until git is initialized.

## File map

### Create

- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRewriteClient.java` — provider-agnostic rewrite client interface
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRewriteClientFactory.java` — resolves the concrete rewrite client for a `ProviderTarget`
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClient.java` — reusable OpenAI-compatible relay client used for Claude/GPT/Gemini
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmClientConfiguration.java` — Spring bean wiring for per-provider relay clients
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmConfigurationException.java` — explicit provider config error
- `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRequestException.java` — explicit upstream request error
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriterTest.java` — unit tests for provider routing and no-fallback behavior
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationServiceTest.java` — unit tests for persistence on success and no persistence on failure
- `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClientTest.java` — unit tests for relay-client config validation and response parsing

### Modify

- `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java` — route all providers through `LlmRewriteClientFactory` and remove silent fallback
- `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiExceptionHandler.java` — surface provider config/request failures to the frontend
- `backend/src/main/resources/application.yml` — sanitize secrets and add per-provider relay config for Claude/GPT/Gemini
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/ProviderAdapterFactoryTest.java` — remove the outdated `DefaultPromptRewriter` constructor usage
- `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java` — mock `PromptOptimizationService` so success and failure responses can be tested without a real relay call
- `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleResponsesClientTest.java` — delete after the new relay-client test covers response parsing, or convert it into a thin parser test if you prefer to keep the file

### No code changes expected

- `frontend/src/api.js`
- `frontend/src/views/OptimizeView.vue`

The frontend already sends the correct stable contract: `rawPrompt`, `contextNote`, `targetProvider`.

---

### Task 1: Route `DefaultPromptRewriter` through provider clients

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRewriteClient.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRewriteClientFactory.java`
- Create: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriterTest.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java`
- Modify: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/ProviderAdapterFactoryTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriterTest.java`

- [ ] **Step 1: Write the failing routing/no-fallback tests**

```java
package com.tishicigongchang.promptfactory.optimize.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tishicigongchang.promptfactory.llm.LlmRewriteClient;
import com.tishicigongchang.promptfactory.llm.LlmRewriteClientFactory;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefaultPromptRewriterTest {

    @Test
    void routesSelectedProviderToMatchingClient() {
        RecordingClient claude = new RecordingClient(ProviderTarget.CLAUDE, "claude-result");
        RecordingClient gpt = new RecordingClient(ProviderTarget.GPT, "gpt-result");
        RecordingClient gemini = new RecordingClient(ProviderTarget.GEMINI, "gemini-result");

        DefaultPromptRewriter rewriter = new DefaultPromptRewriter(
                adapterFactory(),
                new LlmRewriteClientFactory(List.of(claude, gpt, gemini))
        );

        String result = rewriter.rewrite(
                new OptimizeRequest("写文章", "面向产品经理", ProviderTarget.GEMINI),
                plan()
        );

        assertThat(result).isEqualTo("gemini-result");
        assertThat(gemini.calls).isEqualTo(1);
        assertThat(claude.calls).isZero();
        assertThat(gpt.calls).isZero();
        assertThat(gemini.systemPrompt).contains("角色定义");
        assertThat(gemini.userPrompt).contains("目标模型：GEMINI");
    }

    @Test
    void propagatesProviderClientFailureInsteadOfReturningFallbackPrompt() {
        DefaultPromptRewriter rewriter = new DefaultPromptRewriter(
                adapterFactory(),
                new LlmRewriteClientFactory(List.of(new FailingClient(ProviderTarget.CLAUDE)))
        );

        assertThatThrownBy(() -> rewriter.rewrite(
                new OptimizeRequest("写文章", "面向产品经理", ProviderTarget.CLAUDE),
                plan()
        )).isInstanceOf(IllegalStateException.class)
          .hasMessage("relay unavailable");
    }

    private static ProviderAdapterFactory adapterFactory() {
        return new ProviderAdapterFactory(List.of(
                new ClaudeProviderAdapter(),
                new GptProviderAdapter(),
                new GeminiProviderAdapter()
        ));
    }

    private static OptimizationPlan plan() {
        return new OptimizationPlan("补结构", "任务-背景-要求-输出", "明确约束", "专业", "CLAUDE_HINT");
    }

    private static final class RecordingClient implements LlmRewriteClient {
        private final ProviderTarget provider;
        private final String result;
        private int calls;
        private String systemPrompt;
        private String userPrompt;

        private RecordingClient(ProviderTarget provider, String result) {
            this.provider = provider;
            this.result = result;
        }

        @Override
        public ProviderTarget provider() {
            return provider;
        }

        @Override
        public String rewritePrompt(String systemPrompt, String userPrompt) {
            this.calls++;
            this.systemPrompt = systemPrompt;
            this.userPrompt = userPrompt;
            return result;
        }
    }

    private static final class FailingClient implements LlmRewriteClient {
        private final ProviderTarget provider;

        private FailingClient(ProviderTarget provider) {
            this.provider = provider;
        }

        @Override
        public ProviderTarget provider() {
            return provider;
        }

        @Override
        public String rewritePrompt(String systemPrompt, String userPrompt) {
            throw new IllegalStateException("relay unavailable");
        }
    }
}
```

- [ ] **Step 2: Run the new test and confirm it fails to compile**

Run:

```bash
mvn -f backend/pom.xml -Dtest=DefaultPromptRewriterTest test
```

Expected: FAIL with compilation errors for missing `LlmRewriteClient`, `LlmRewriteClientFactory`, and the old `DefaultPromptRewriter` constructor.

- [ ] **Step 3: Add the client interface and factory**

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRewriteClient.java`

```java
package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;

public interface LlmRewriteClient {
    ProviderTarget provider();
    String rewritePrompt(String systemPrompt, String userPrompt);
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRewriteClientFactory.java`

```java
package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class LlmRewriteClientFactory {

    private final Map<ProviderTarget, LlmRewriteClient> clients;

    public LlmRewriteClientFactory(List<LlmRewriteClient> clients) {
        this.clients = clients.stream().collect(Collectors.toMap(LlmRewriteClient::provider, Function.identity()));
    }

    public LlmRewriteClient getClient(ProviderTarget provider) {
        LlmRewriteClient client = clients.get(provider);
        if (client == null) {
            throw new IllegalStateException("No rewrite client registered for provider: " + provider);
        }
        return client;
    }
}
```

- [ ] **Step 4: Replace GPT-only rewrite logic with provider-based routing**

Replace `backend/src/main/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriter.java` with:

```java
package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.llm.LlmRewriteClient;
import com.tishicigongchang.promptfactory.llm.LlmRewriteClientFactory;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptRewriter implements PromptRewriter {

    private final ProviderAdapterFactory providerAdapterFactory;
    private final LlmRewriteClientFactory llmRewriteClientFactory;

    public DefaultPromptRewriter(
            ProviderAdapterFactory providerAdapterFactory,
            LlmRewriteClientFactory llmRewriteClientFactory
    ) {
        this.providerAdapterFactory = providerAdapterFactory;
        this.llmRewriteClientFactory = llmRewriteClientFactory;
    }

    @Override
    public String rewrite(OptimizeRequest request, OptimizationPlan plan) {
        String context = request.contextNote() == null || request.contextNote().isBlank()
                ? "无额外背景"
                : request.contextNote();
        ProviderAdapter adapter = providerAdapterFactory.getAdapter(request.targetProvider());
        LlmRewriteClient client = llmRewriteClientFactory.getClient(request.targetProvider());

        return client.rewritePrompt(
                buildSystemPrompt(adapter, plan),
                buildUserPrompt(request, plan, context)
        );
    }

    private String buildSystemPrompt(ProviderAdapter adapter, OptimizationPlan plan) {
        return "你是一个专业的提示词优化专家。\n\n"
                + "你的任务是把用户输入重写为一份可直接用于目标模型的高质量提示词。\n"
                + "只输出最终优化后的提示词，不要解释，不要列出分析过程，不要使用代码块。\n\n"
                + "目标模型偏好：\n"
                + "- 角色定义：" + adapter.systemRoleAdvice() + "\n"
                + "- 输出格式：" + adapter.outputFormatAdvice() + "\n"
                + "- 约束方式：" + adapter.constraintAdvice() + "\n\n"
                + "重写策略：" + plan.rewriteStrategy() + "\n"
                + "结构决策：" + plan.structureDecisions() + "\n"
                + "约束策略：" + plan.constraintPolicy() + "\n"
                + "语气策略：" + plan.tonePolicy();
    }

    private String buildUserPrompt(OptimizeRequest request, OptimizationPlan plan, String context) {
        return "原始提示词：\n"
                + request.rawPrompt() + "\n\n"
                + "补充背景：\n"
                + context + "\n\n"
                + "目标模型：" + request.targetProvider().name() + "\n\n"
                + "请根据以上信息输出一版完整、可直接使用的优化提示词。\n"
                + "要求：保持核心意图不变，补足角色、上下文、约束和输出要求，避免冗余。\n\n"
                + "内部规划参考：\n"
                + "- 重写策略：" + plan.rewriteStrategy() + "\n"
                + "- 结构决策：" + plan.structureDecisions() + "\n"
                + "- 约束策略：" + plan.constraintPolicy();
    }
}
```

Also delete the outdated `rewriterIncludesProviderAdvice()` case from `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/ProviderAdapterFactoryTest.java`, because that behavior is now covered in `DefaultPromptRewriterTest` and the constructor signature has changed.

- [ ] **Step 5: Run the routing tests and confirm they pass**

Run:

```bash
mvn -f backend/pom.xml -Dtest=DefaultPromptRewriterTest,ProviderAdapterFactoryTest test
```

Expected: PASS for all provider-adapter and rewriter-routing tests.

- [ ] **Step 6: Checkpoint**

Manually confirm the diff only touches the routing seam (`DefaultPromptRewriter` + new llm interface/factory + test cleanup) and does not alter controller, service, or frontend code yet.

---

### Task 2: Add relay-backed per-provider OpenAI-compatible clients and sanitize config

**Files:**
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClient.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmClientConfiguration.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmConfigurationException.java`
- Create: `backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRequestException.java`
- Create: `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClientTest.java`
- Modify: `backend/src/main/resources/application.yml`
- Delete or convert: `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleResponsesClientTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClientTest.java`

- [ ] **Step 1: Write failing relay-client tests**

```java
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
                ProviderTarget.CLAUDE,
                objectMapper,
                "",
                "https://relay.example/v1",
                "claude-3-5-sonnet"
        );

        assertThatThrownBy(() -> client.rewritePrompt("system", "user"))
                .isInstanceOf(LlmConfigurationException.class)
                .hasMessage("app.llm.claude.api-key is required");
    }

    @Test
    void failsWhenBaseUrlIsMissing() {
        OpenAiCompatibleLlmRewriteClient client = new OpenAiCompatibleLlmRewriteClient(
                ProviderTarget.GEMINI,
                objectMapper,
                "relay-key",
                " ",
                "gemini-2.5-pro"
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

        assertThat(OpenAiCompatibleLlmRewriteClient.extractOutputText(objectMapper, response))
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

        assertThat(OpenAiCompatibleLlmRewriteClient.extractOutputText(objectMapper, response))
                .isEqualTo("第一段\n第二段");
    }
}
```

- [ ] **Step 2: Run the relay-client tests and confirm they fail**

Run:

```bash
mvn -f backend/pom.xml -Dtest=OpenAiCompatibleLlmRewriteClientTest test
```

Expected: FAIL with missing class errors for `OpenAiCompatibleLlmRewriteClient`, `LlmConfigurationException`, and `LlmRequestException`.

- [ ] **Step 3: Add explicit exception types**

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmConfigurationException.java`

```java
package com.tishicigongchang.promptfactory.llm;

public class LlmConfigurationException extends RuntimeException {
    public LlmConfigurationException(String message) {
        super(message);
    }
}
```

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmRequestException.java`

```java
package com.tishicigongchang.promptfactory.llm;

public class LlmRequestException extends RuntimeException {
    public LlmRequestException(String message) {
        super(message);
    }
}
```

- [ ] **Step 4: Implement the reusable OpenAI-compatible relay client**

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClient.java`

```java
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

    private final ProviderTarget provider;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final Duration timeout = Duration.ofSeconds(60);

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
                "input", List.of(
                        Map.of("role", "system", "content", List.of(Map.of("type", "text", "text", systemPrompt))),
                        Map.of("role", "user", "content", List.of(Map.of("type", "text", "text", userPrompt)))
                ),
                "temperature", 0.2,
                "max_output_tokens", 2048
        );

        String responseBody = WebClient.builder()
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
                .block(timeout);

        if (responseBody == null || responseBody.isBlank()) {
            throw new LlmRequestException("OpenAI-compatible response was empty for " + provider.name());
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

            throw new LlmRequestException("OpenAI-compatible response did not contain output text for " + provider.name());
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmRequestException("Failed to parse OpenAI-compatible response for " + provider.name());
        }
    }

    private String propertyPrefix() {
        return switch (provider) {
            case CLAUDE -> "app.llm.claude";
            case GPT -> "app.llm.gpt";
            case GEMINI -> "app.llm.gemini";
        };
    }

    private static String requireValue(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new LlmConfigurationException(propertyName + " is required");
        }
        return value.trim();
    }

    private static String normalizeBaseUrl(String baseUrl) {
        return baseUrl.replaceAll("/+$", "").endsWith("/v1")
                ? baseUrl.replaceAll("/+$", "")
                : baseUrl.replaceAll("/+$", "") + "/v1";
    }
}
```

- [ ] **Step 5: Wire three provider beans with separate config**

`backend/src/main/java/com/tishicigongchang/promptfactory/llm/LlmClientConfiguration.java`

```java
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
}
```

- [ ] **Step 6: Sanitize `application.yml` and remove the committed secret / relay default**

Replace the current `app.llm` block in `backend/src/main/resources/application.yml` with:

```yaml
app:
  jwt:
    issuer: prompt-factory
    secret: change-this-to-a-32-byte-secret-key
    access-token-minutes: 120
  cors:
    allowed-origins: http://localhost:5173
  llm:
    claude:
      api-key: ${CLAUDE_API_KEY:}
      base-url: ${CLAUDE_BASE_URL:}
      model: ${CLAUDE_MODEL:claude-3-5-sonnet-20241022}
    gpt:
      api-key: ${OPENAI_API_KEY:}
      base-url: ${OPENAI_BASE_URL:}
      model: ${OPENAI_MODEL:gpt-5.4}
    gemini:
      api-key: ${GEMINI_API_KEY:}
      base-url: ${GEMINI_BASE_URL:}
      model: ${GEMINI_MODEL:gemini-2.5-pro}
```

This removes the committed key and the unrelated hardcoded relay URL.

- [ ] **Step 7: Run relay-client tests and confirm they pass**

Run:

```bash
mvn -f backend/pom.xml -Dtest=OpenAiCompatibleLlmRewriteClientTest test
```

Expected: PASS for config validation and response parsing tests.

- [ ] **Step 8: Checkpoint**

Manually confirm the new client layer is reusable and that all three providers now have separate `api-key/base-url/model` config slots even though they share the same relay protocol.

---

### Task 3: Surface provider failures and prevent fake-success persistence

**Files:**
- Create: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationServiceTest.java`
- Modify: `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiExceptionHandler.java`
- Modify: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationServiceTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`

- [ ] **Step 1: Write failing service tests for persistence behavior**

```java
package com.tishicigongchang.promptfactory.optimize;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.tishicigongchang.promptfactory.history.PromptHistoryMapper;
import com.tishicigongchang.promptfactory.history.PromptHistoryRecord;
import com.tishicigongchang.promptfactory.llm.LlmRequestException;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import com.tishicigongchang.promptfactory.optimize.engine.OptimizationEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PromptOptimizationServiceTest {

    @Mock
    private PromptHistoryMapper promptHistoryMapper;

    @Mock
    private OptimizationEngine optimizationEngine;

    @InjectMocks
    private PromptOptimizationService promptOptimizationService;

    @Test
    void doesNotPersistHistoryWhenRewriteFails() {
        given(optimizationEngine.optimize(any(OptimizeRequest.class)))
                .willThrow(new LlmRequestException("relay unavailable"));

        assertThatThrownBy(() -> promptOptimizationService.optimize(
                7L,
                new OptimizeRequest("写文章", "面向产品经理", ProviderTarget.CLAUDE)
        )).isInstanceOf(LlmRequestException.class)
         .hasMessage("relay unavailable");

        verify(promptHistoryMapper, never()).insert(any());
        verify(promptHistoryMapper, never()).findLatestByUserId(any());
    }

    @Test
    void persistsHistoryAfterSuccessfulOptimization() {
        given(optimizationEngine.optimize(any(OptimizeRequest.class))).willReturn("优化后的提示词");
        given(promptHistoryMapper.findLatestByUserId(7L))
                .willReturn(new PromptHistoryRecord(99L, 7L, ProviderTarget.CLAUDE, "优化后的提示词", null));

        OptimizeResponse response = promptOptimizationService.optimize(
                7L,
                new OptimizeRequest("写文章", "面向产品经理", ProviderTarget.CLAUDE)
        );

        verify(promptHistoryMapper).insert(any(PromptHistoryRecord.class));
        assertThat(response.requestId()).isEqualTo(99L);
        assertThat(response.finalPrompt()).isEqualTo("优化后的提示词");
        assertThat(response.status()).isEqualTo("SUCCEEDED");
    }
}
```

- [ ] **Step 2: Update controller tests to assert success and error messages without a real relay call**

Replace `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java` with:

```java
package com.tishicigongchang.promptfactory.optimize;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tishicigongchang.promptfactory.auth.JwtTokenService;
import com.tishicigongchang.promptfactory.llm.LlmConfigurationException;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import com.tishicigongchang.promptfactory.user.UserAccount;
import com.tishicigongchang.promptfactory.user.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OptimizeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockBean
    private PromptOptimizationService promptOptimizationService;

    @Test
    void returnsFinalPromptWhenOptimizationSucceeds() throws Exception {
        String username = "optuser" + System.nanoTime();
        userMapper.insert(new UserAccount(null, username, "hash-value"));
        UserAccount user = userMapper.findByUsername(username);
        String token = jwtTokenService.generateToken(user.id(), user.username());

        given(promptOptimizationService.optimize(eq(user.id()), any()))
                .willReturn(new OptimizeResponse(1L, "优化后的提示词", ProviderTarget.CLAUDE, "SUCCEEDED"));

        mockMvc.perform(post("/api/optimize")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rawPrompt":"写一篇文章",
                              "contextNote":"面向产品经理，要求结构清晰",
                              "targetProvider":"CLAUDE"
                            }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalPrompt").value("优化后的提示词"))
                .andExpect(jsonPath("$.targetProvider").value("CLAUDE"));
    }

    @Test
    void returnsProviderErrorMessageWhenConfigurationIsInvalid() throws Exception {
        String username = "optuser" + System.nanoTime();
        userMapper.insert(new UserAccount(null, username, "hash-value"));
        UserAccount user = userMapper.findByUsername(username);
        String token = jwtTokenService.generateToken(user.id(), user.username());

        given(promptOptimizationService.optimize(eq(user.id()), any()))
                .willThrow(new LlmConfigurationException("app.llm.claude.base-url is required"));

        mockMvc.perform(post("/api/optimize")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rawPrompt":"写一篇文章",
                              "contextNote":"面向产品经理，要求结构清晰",
                              "targetProvider":"CLAUDE"
                            }
                        """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("UPSTREAM_CONFIG_ERROR"))
                .andExpect(jsonPath("$.message").value("app.llm.claude.base-url is required"));
    }
}
```

- [ ] **Step 3: Run service/controller tests and confirm they fail**

Run:

```bash
mvn -f backend/pom.xml -Dtest=PromptOptimizationServiceTest,OptimizeControllerTest test
```

Expected: FAIL because `ApiExceptionHandler` does not yet translate `LlmConfigurationException` / `LlmRequestException`, and `PromptOptimizationServiceTest` does not exist yet.

- [ ] **Step 4: Translate provider failures in `ApiExceptionHandler`**

Update `backend/src/main/java/com/tishicigongchang/promptfactory/common/ApiExceptionHandler.java` to include:

```java
package com.tishicigongchang.promptfactory.common;

import com.tishicigongchang.promptfactory.llm.LlmConfigurationException;
import com.tishicigongchang.promptfactory.llm.LlmRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(new ApiError("INVALID_INPUT", ex.getMessage()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiError("AUTH_FAILED", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("validation failed");
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_FAILED", message));
    }

    @ExceptionHandler(LlmConfigurationException.class)
    public ResponseEntity<ApiError> handleLlmConfiguration(LlmConfigurationException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("UPSTREAM_CONFIG_ERROR", ex.getMessage()));
    }

    @ExceptionHandler(LlmRequestException.class)
    public ResponseEntity<ApiError> handleLlmRequest(LlmRequestException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError("UPSTREAM_REQUEST_FAILED", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL_ERROR", "an unexpected error occurred"));
    }
}
```

No `PromptOptimizationService` production change is required: it already inserts history only after `optimizationEngine.optimize(request)` returns successfully.

- [ ] **Step 5: Run service/controller tests and confirm they pass**

Run:

```bash
mvn -f backend/pom.xml -Dtest=PromptOptimizationServiceTest,OptimizeControllerTest test
```

Expected: PASS for success-path persistence, no-persistence-on-failure, controller success JSON, and explicit error JSON.

- [ ] **Step 6: Checkpoint**

Manually confirm the frontend-visible error message now comes from backend exception translation rather than a generic fallback success path.

---

### Task 4: Final regression and config verification

**Files:**
- Modify: `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleResponsesClientTest.java` or delete it if superseded
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/ApplicationBootstrapTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultOptimizationEngineTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/ProviderAdapterFactoryTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/engine/DefaultPromptRewriterTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/PromptOptimizationServiceTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/optimize/OptimizeControllerTest.java`
- Test: `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleLlmRewriteClientTest.java`

- [ ] **Step 1: Remove the superseded old relay test file**

If `backend/src/test/java/com/tishicigongchang/promptfactory/llm/OpenAiCompatibleResponsesClientTest.java` is now redundant, delete it. If you prefer not to delete it, replace its contents with a one-line redirect comment-free class name change and keep only the new `OpenAiCompatibleLlmRewriteClientTest` file as the active test.

- [ ] **Step 2: Run the focused backend regression set**

Run:

```bash
mvn -f backend/pom.xml -Dtest=ApplicationBootstrapTest,DefaultOptimizationEngineTest,ProviderAdapterFactoryTest,DefaultPromptRewriterTest,PromptOptimizationServiceTest,OptimizeControllerTest,OpenAiCompatibleLlmRewriteClientTest test
```

Expected: PASS for bootstrap, provider routing, service persistence rules, controller error surfacing, and relay-client config parsing.

- [ ] **Step 3: Run the full backend test suite**

Run:

```bash
mvn -f backend/pom.xml -Dspring.profiles.active=test test
```

Expected: BUILD SUCCESS.

- [ ] **Step 4: Verify the frontend contract stayed unchanged**

Run:

```bash
mvn -f backend/pom.xml -Dtest=OptimizeControllerTest test
```

Then manually re-open:
- `frontend/src/api.js`
- `frontend/src/views/OptimizeView.vue`

Confirm both still use only:
- `rawPrompt`
- `contextNote`
- `targetProvider`

No frontend edit should be necessary for this implementation.

- [ ] **Step 5: Manual runtime smoke check**

With real relay environment variables set, run:

```bash
mvn -f backend/pom.xml spring-boot:run
```

In another shell, call the endpoint using a real login token and test one provider with valid config, then one provider with an intentionally blank `*_BASE_URL` or `*_API_KEY`.

Expected:
- valid provider config → `200` with non-empty `finalPrompt`
- invalid provider config → explicit error JSON with `UPSTREAM_CONFIG_ERROR`
- no case returns a fake success template when the relay call fails

- [ ] **Step 6: Final checkpoint**

Manually confirm the acceptance criteria from `docs/superpowers/specs/2026-04-28-provider-backed-optimization-design.md` are all satisfied:
- Claude/GPT/Gemini each route through backend-managed relay config
- per-provider `api-key/base-url/model` are independent
- relay/config errors surface explicitly
- failed optimize requests do not persist history
- frontend payload remains unchanged

---

## Self-review

### Spec coverage

- Real provider routing for Claude/GPT/Gemini → Task 1 + Task 2
- Backend-only config → Task 2
- Explicit failure behavior → Task 3
- No silent fallback → Task 1 + Task 3
- Success still persists history → Task 3
- Frontend payload unchanged → Task 4
- Remove committed secret / suspicious relay default → Task 2

No spec gaps found.

### Placeholder scan

- No `TODO`, `TBD`, or “appropriate error handling” placeholders remain.
- Every code-changing step includes concrete file paths and code blocks.
- Every verification step includes exact commands and expected outcomes.

### Type consistency

- `LlmRewriteClientFactory.getClient(ProviderTarget)` is the only factory method name used.
- `LlmRewriteClient.rewritePrompt(String systemPrompt, String userPrompt)` is the only client call shape used.
- `LlmConfigurationException` and `LlmRequestException` are the only custom provider error types surfaced to the API layer.
- `OpenAiCompatibleLlmRewriteClient` is the shared relay client class used for all three providers.
