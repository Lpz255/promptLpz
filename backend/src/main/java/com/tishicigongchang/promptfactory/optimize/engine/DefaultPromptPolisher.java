package com.tishicigongchang.promptfactory.optimize.engine;

import org.springframework.stereotype.Component;

@Component
public class DefaultPromptPolisher implements PromptPolisher {
    @Override
    public String polish(String rewritten) {
        return rewritten.replace("\n\n\n", "\n\n").trim();
    }
}
