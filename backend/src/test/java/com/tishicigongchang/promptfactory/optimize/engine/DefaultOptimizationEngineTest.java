package com.tishicigongchang.promptfactory.optimize.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.junit.jupiter.api.Test;

class DefaultOptimizationEngineTest {

    @Test
    void runsAnalyzePlanRewritePolishInOrder() {
        PromptAnalyzer analyzer = request -> new OptimizationAnalysis(
            "write article",
            "text",
            "role,output",
            "vague",
            "fill structure",
            "CLAUDE_HINT",
            false, false, false, false, false, 1,
            PromptLanguage.ENGLISH,
            PromptType.GENERAL,
            false,
            "SHORT"
        );
        PromptPlanner planner = analysis -> new OptimizationPlan("fill structure", "task", "constraints", "tone", "CLAUDE_HINT");
        PromptRewriter rewriter = (request, analysis, plan) -> "draft";
        PromptPolisher polisher = rewritten -> rewritten + "-polished";

        DefaultOptimizationEngine engine = new DefaultOptimizationEngine(analyzer, planner, rewriter, polisher);
        String result = engine.optimize(new OptimizeRequest("write article", "for a product manager", ProviderTarget.CLAUDE, OptimizationMode.CODING));

        assertThat(result).isEqualTo("draft-polished");
    }

    @Test
    void returnsRewriteResultWhenPolishFails() {
        PromptAnalyzer analyzer = request -> new OptimizationAnalysis(
            "write article",
            "text",
            "role,output",
            "vague",
            "fill structure",
            "GPT_HINT",
            false, false, false, false, false, 1,
            PromptLanguage.ENGLISH,
            PromptType.GENERAL,
            false,
            "SHORT"
        );
        PromptPlanner planner = analysis -> new OptimizationPlan("fill structure", "task", "constraints", "tone", "GPT_HINT");
        PromptRewriter rewriter = (request, analysis, plan) -> "draft";
        PromptPolisher polisher = rewritten -> { throw new IllegalStateException("boom"); };

        DefaultOptimizationEngine engine = new DefaultOptimizationEngine(analyzer, planner, rewriter, polisher);
        String result = engine.optimize(new OptimizeRequest("write article", "", ProviderTarget.GPT, OptimizationMode.CODING));

        assertThat(result).isEqualTo("draft");
    }
}
