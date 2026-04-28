package com.tishicigongchang.promptfactory.optimize.engine;

import org.springframework.stereotype.Component;

@Component
public class DefaultPromptPlanner implements PromptPlanner {
    @Override
    public OptimizationPlan plan(OptimizationAnalysis analysis) {
        return new OptimizationPlan(
            "expand and structure",
            "任务-背景-步骤-输出",
            "explicit boundaries and expected output",
            "professional and direct",
            analysis.providerHints()
        );
    }
}
