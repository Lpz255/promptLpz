package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

@FunctionalInterface
public interface PromptRewriter {
    String rewrite(OptimizeRequest request, OptimizationPlan plan);
}
