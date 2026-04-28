package com.tishicigongchang.promptfactory.optimize.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.junit.jupiter.api.Test;

class DefaultOptimizationEngineTest {

    @Test
    void runsAnalyzePlanRewritePolishInOrder() {
        PromptAnalyzer analyzer = request -> new OptimizationAnalysis("写文章", "text", "角色,输出", "模糊", "补结构", "CLAUDE_HINT");
        PromptPlanner planner = analysis -> new OptimizationPlan("补结构", "任务-背景-要求-输出", "明确约束", "专业", "CLAUDE_HINT");
        PromptRewriter rewriter = (request, plan) -> "初稿";
        PromptPolisher polisher = rewritten -> rewritten + "-润色";

        DefaultOptimizationEngine engine = new DefaultOptimizationEngine(analyzer, planner, rewriter, polisher);
        String result = engine.optimize(new OptimizeRequest("写文章", "面向产品经理", ProviderTarget.CLAUDE));

        assertThat(result).isEqualTo("初稿-润色");
    }

    @Test
    void returnsRewriteResultWhenPolishFails() {
        PromptAnalyzer analyzer = request -> new OptimizationAnalysis("写文章", "text", "角色,输出", "模糊", "补结构", "GPT_HINT");
        PromptPlanner planner = analysis -> new OptimizationPlan("补结构", "任务-背景-要求-输出", "明确约束", "专业", "GPT_HINT");
        PromptRewriter rewriter = (request, plan) -> "初稿";
        PromptPolisher polisher = rewritten -> { throw new IllegalStateException("boom"); };

        DefaultOptimizationEngine engine = new DefaultOptimizationEngine(analyzer, planner, rewriter, polisher);
        String result = engine.optimize(new OptimizeRequest("写文章", "", ProviderTarget.GPT));

        assertThat(result).isEqualTo("初稿");
    }
}
