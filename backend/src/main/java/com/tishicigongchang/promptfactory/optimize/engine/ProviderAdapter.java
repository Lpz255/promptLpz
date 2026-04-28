package com.tishicigongchang.promptfactory.optimize.engine;

public interface ProviderAdapter {
    String systemRoleAdvice();
    String outputFormatAdvice();
    String constraintAdvice();
}
