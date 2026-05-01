package com.tishicigongchang.promptfactory.optimize.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProviderAdapterFactoryTest {

    @Test
    void resolvesClaudeAdapter() {
        List<ProviderAdapter> adapters = List.of(new ClaudeProviderAdapter(), new GptProviderAdapter(), new GeminiProviderAdapter());
        ProviderAdapterFactory factory = new ProviderAdapterFactory(adapters);
        ProviderAdapter adapter = factory.getAdapter(ProviderTarget.CLAUDE);
        assertThat(adapter).isInstanceOf(ClaudeProviderAdapter.class);
        assertThat(adapter.systemRoleAdvice()).containsIgnoringCase("XML");
    }

    @Test
    void resolvesGptAdapter() {
        List<ProviderAdapter> adapters = List.of(new ClaudeProviderAdapter(), new GptProviderAdapter(), new GeminiProviderAdapter());
        ProviderAdapterFactory factory = new ProviderAdapterFactory(adapters);
        ProviderAdapter adapter = factory.getAdapter(ProviderTarget.GPT);
        assertThat(adapter).isInstanceOf(GptProviderAdapter.class);
        assertThat(adapter.systemRoleAdvice()).containsIgnoringCase("system");
    }

    @Test
    void resolvesGeminiAdapter() {
        List<ProviderAdapter> adapters = List.of(new ClaudeProviderAdapter(), new GptProviderAdapter(), new GeminiProviderAdapter());
        ProviderAdapterFactory factory = new ProviderAdapterFactory(adapters);
        ProviderAdapter adapter = factory.getAdapter(ProviderTarget.GEMINI);
        assertThat(adapter).isInstanceOf(GeminiProviderAdapter.class);
        assertThat(adapter.systemRoleAdvice()).containsIgnoringCase("叙述");
    }

    @Test
    void fallsBackToClaudeForUnknownProvider() {
        ProviderAdapterFactory factory = new ProviderAdapterFactory(List.of(new ClaudeProviderAdapter()));
        ProviderAdapter adapter = factory.getAdapter(ProviderTarget.GPT);
        assertThat(adapter).isInstanceOf(ClaudeProviderAdapter.class);
    }

    @Test
    void resolvesCodexAdapter() {
        List<ProviderAdapter> adapters = List.of(new ClaudeProviderAdapter(), new GptProviderAdapter(), new GeminiProviderAdapter(), new CodexProviderAdapter());
        ProviderAdapterFactory factory = new ProviderAdapterFactory(adapters);
        ProviderAdapter adapter = factory.getAdapter(ProviderTarget.CODEX);
        assertThat(adapter).isInstanceOf(CodexProviderAdapter.class);
        assertThat(adapter.systemRoleAdvice()).containsIgnoringCase("Codex");
    }
}
