package com.tishicigongchang.promptfactory.optimize.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tishicigongchang.promptfactory.llm.LlmRewriteClient;
import com.tishicigongchang.promptfactory.llm.LlmRewriteClientFactory;
import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DefaultPromptRewriterTest {

    @ParameterizedTest
    @EnumSource(value = ProviderTarget.class, names = {"CLAUDE", "GPT", "GEMINI"})
    void routesSelectedProviderToMatchingClient(ProviderTarget target) {
        RecordingClient claude = new RecordingClient(ProviderTarget.CLAUDE, "claude-result");
        RecordingClient gpt = new RecordingClient(ProviderTarget.GPT, "gpt-result");
        RecordingClient gemini = new RecordingClient(ProviderTarget.GEMINI, "gemini-result");

        DefaultPromptRewriter rewriter = new DefaultPromptRewriter(
                adapterFactory(),
                new LlmRewriteClientFactory(List.of(claude, gpt, gemini))
        );

        String result = rewriter.rewrite(
                new OptimizeRequest("write code", "help with implementation", target, OptimizationMode.CODING),
                analysis(),
                plan()
        );

        RecordingClient expected;
        if (target == ProviderTarget.CLAUDE) {
            expected = claude;
        } else if (target == ProviderTarget.GPT) {
            expected = gpt;
        } else {
            expected = gemini;
        }
        assertThat(result).isEqualTo(expected.result);
        assertThat(expected.calls).isEqualTo(1);
        assertThat(claude.calls + gpt.calls + gemini.calls).isEqualTo(1);
        assertThat(expected.systemPrompt).contains("coding assistants");
        assertThat(expected.systemPrompt).contains("not product planning");
        assertThat(expected.userPrompt).contains("coding assistant");
        assertThat(expected.userPrompt).contains(target.name());
    }

    @Test
    void rewritesForDesignModeWhenRequested() {
        RecordingClient client = new RecordingClient(ProviderTarget.GPT, "design-result");
        DefaultPromptRewriter rewriter = new DefaultPromptRewriter(
                adapterFactory(),
                new LlmRewriteClientFactory(List.of(client))
        );

        String result = rewriter.rewrite(
                new OptimizeRequest("design a landing page", "for a fintech onboarding flow", ProviderTarget.GPT, OptimizationMode.DESIGN),
                analysis(),
                designPlan()
        );

        assertThat(result).isEqualTo("design-result");
        assertThat(client.systemPrompt).contains("design assistants");
        assertThat(client.systemPrompt).contains("not software implementation");
        assertThat(client.userPrompt).contains("design assistant");
        assertThat(client.userPrompt).contains("DESIGN");
    }

    @Test
    void propagatesProviderClientFailureInsteadOfReturningFallbackPrompt() {
        DefaultPromptRewriter rewriter = new DefaultPromptRewriter(
                adapterFactory(),
                new LlmRewriteClientFactory(List.of(new FailingClient(ProviderTarget.CLAUDE)))
        );

        assertThatThrownBy(() -> rewriter.rewrite(
                new OptimizeRequest("write code", "help with implementation", ProviderTarget.CLAUDE, OptimizationMode.CODING),
                analysis(),
                plan()
        )).isInstanceOf(IllegalStateException.class)
                .hasMessage("relay unavailable");
    }

    private static OptimizationAnalysis analysis() {
        return new OptimizationAnalysis(
                "write code",
                "coding-assistant prompt",
                "none detected",
                "none detected",
                "refine and tighten the existing well-structured prompt",
                "GPT coding assistant",
                true, true, true, true, false, 8,
                PromptLanguage.ENGLISH,
                PromptType.CODING,
                true,
                "MEDIUM"
        );
    }

    private static ProviderAdapterFactory adapterFactory() {
        return new ProviderAdapterFactory(List.of(
                new ClaudeProviderAdapter(),
                new GptProviderAdapter(),
                new GeminiProviderAdapter()
        ));
    }

    private static OptimizationPlan plan() {
        return new OptimizationPlan(
                "rewrite for a coding assistant",
                "role - codebase context - concrete coding task - constraints - expected deliverable - verification",
                "be explicit about code constraints and expected output",
                "concise and technical",
                "CLAUDE_HINT"
        );
    }

    private static OptimizationPlan designPlan() {
        return new OptimizationPlan(
                "rewrite for a design assistant",
                "role - product context - design task - visual direction - constraints - expected deliverable",
                "be explicit about design goals and output format",
                "clear and design-oriented",
                "GPT_HINT"
        );
    }

    private static final class RecordingClient implements LlmRewriteClient {
        final ProviderTarget provider;
        final String result;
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
