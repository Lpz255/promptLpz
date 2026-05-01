package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;

public interface LlmRewriteClient {
    ProviderTarget provider();
    String rewritePrompt(String systemPrompt, String userPrompt);
}
