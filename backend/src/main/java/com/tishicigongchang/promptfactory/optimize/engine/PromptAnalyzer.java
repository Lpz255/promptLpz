package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

@FunctionalInterface
public interface PromptAnalyzer {
    OptimizationAnalysis analyze(OptimizeRequest request);
}
