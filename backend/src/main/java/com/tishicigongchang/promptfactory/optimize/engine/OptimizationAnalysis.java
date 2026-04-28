package com.tishicigongchang.promptfactory.optimize.engine;

public record OptimizationAnalysis(
    String taskIntent,
    String outputType,
    String missingElements,
    String riskFactors,
    String optimizationGoals,
    String providerHints
) {}
