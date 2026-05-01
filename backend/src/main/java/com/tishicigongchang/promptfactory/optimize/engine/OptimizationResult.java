package com.tishicigongchang.promptfactory.optimize.engine;

import java.util.Map;

public record OptimizationResult(
    String finalPrompt,
    Map<String, Object> meta
) {}
