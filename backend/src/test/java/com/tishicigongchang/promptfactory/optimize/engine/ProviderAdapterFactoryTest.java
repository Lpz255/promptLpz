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
    void rewriterIncludesProviderAdvice() {
        List<ProviderAdapter> adapters = List.of(new ClaudeProviderAdapter(), new GptProviderAdapter(), new GeminiProviderAdapter());
        ProviderAdapterFactory factory = new ProviderAdapterFactory(adapters);
        DefaultPromptRewriter rewriter = new DefaultPromptRewriter(factory);
        OptimizationPlan plan = new OptimizationPlan("补结构", "任务-背景-要求-输出", "明确约束", "专业", "CLAUDE_HINT");
        String result = rewriter.rewrite(
                new com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest("写文章", "面向产品经理", ProviderTarget.CLAUDE),
                plan
        );
        assertThat(result).contains("模型适配建议");
        assertThat(result).contains("角色定义");
        assertThat(result).contains("输出格式");
        assertThat(result).contains("约束方式");
    }
}
