package com.tishicigongchang.promptfactory.optimize.engine;

public record OptimizationAnalysis(
    String taskIntent,
    String outputType,
    String missingElements,
    String riskFactors,
    String optimizationGoals,
    String providerHints,
    boolean hasRoleDefinition,
    boolean hasConstraints,
    boolean hasOutputSpec,
    boolean hasContext,
    boolean isVague,
    int specificityScore,
    /** Detected language of the original prompt */
    PromptLanguage language,
    /** Classified prompt intent type */
    PromptType promptType,
    /** Whether the prompt contains examples or few-shot demonstrations */
    boolean hasExamples,
    /** Categorised length: SHORT (<50), MEDIUM (50-300), LONG (300-1500), VERY_LONG (>1500) */
    String lengthCategory
) {}
