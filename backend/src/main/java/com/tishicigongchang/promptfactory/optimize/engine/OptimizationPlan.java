package com.tishicigongchang.promptfactory.optimize.engine;

public record OptimizationPlan(
    String rewriteStrategy,
    String structureDecisions,
    String constraintPolicy,
    String tonePolicy,
    String providerAdaptationNotes
) {}
