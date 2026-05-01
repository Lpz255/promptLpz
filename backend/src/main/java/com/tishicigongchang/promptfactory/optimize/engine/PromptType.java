package com.tishicigongchang.promptfactory.optimize.engine;

/** Classification of the prompt's primary intent. */
public enum PromptType {
    /** Asking a question or seeking an explanation */
    QA,
    /** Requesting content creation (articles, copy, stories, etc.) */
    CREATIVE,
    /** Requesting code implementation, debugging, refactoring */
    CODING,
    /** Requesting analysis, comparison, evaluation */
    ANALYSIS,
    /** Requesting data transformation, extraction, formatting */
    DATA,
    /** Cannot be confidently classified */
    GENERAL
}
