package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultOptimizationEngine implements OptimizationEngine {

    private final PromptAnalyzer analyzer;
    private final PromptPlanner planner;
    private final PromptRewriter rewriter;
    private final PromptPolisher polisher;

    public DefaultOptimizationEngine(PromptAnalyzer analyzer, PromptPlanner planner, PromptRewriter rewriter, PromptPolisher polisher) {
        this.analyzer = analyzer;
        this.planner = planner;
        this.rewriter = rewriter;
        this.polisher = polisher;
    }

    @Override
    public String optimize(OptimizeRequest request) {
        OptimizationAnalysis analysis;
        try {
            analysis = analyzer.analyze(request);
        } catch (Exception ex) {
            analysis = new OptimizationAnalysis(request.rawPrompt(), "text", "role,output,constraints", "analysis degraded", "make it clearer", request.targetProvider().name());
        }

        OptimizationPlan plan;
        try {
            plan = planner.plan(analysis);
        } catch (Exception ex) {
            plan = new OptimizationPlan("补足结构", "任务-背景-要求-输出", "明确边界", "专业", analysis.providerHints());
        }

        String rewritten = rewriter.rewrite(request, plan);
        try {
            return polisher.polish(rewritten);
        } catch (Exception ex) {
            return rewritten;
        }
    }
}
