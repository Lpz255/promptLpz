package com.tishicigongchang.promptfactory.optimize.engine;

@FunctionalInterface
public interface PromptPlanner {
    OptimizationPlan plan(OptimizationAnalysis analysis);
}
