package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptAnalyzer implements PromptAnalyzer {
    @Override
    public OptimizationAnalysis analyze(OptimizeRequest request) {
        return new OptimizationAnalysis(
            request.rawPrompt(),
            "text",
            "role,steps,output,constraints",
            request.rawPrompt().length() < 20 ? "too short" : "general",
            "clarify task and add structure",
            request.targetProvider().name()
        );
    }
}
