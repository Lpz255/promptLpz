package com.tishicigongchang.promptfactory.optimize.engine;

public interface ProviderAdapter {
    String systemRoleAdvice();
    String outputFormatAdvice();
    String constraintAdvice();
    /** Model-specific tips for structuring the prompt (e.g. XML tags, sections, examples). */
    String structureTips();
    /** Things to avoid when writing for this model. */
    String pitfalls();
}
