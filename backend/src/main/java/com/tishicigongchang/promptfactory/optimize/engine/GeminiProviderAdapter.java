package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GeminiProviderAdapter implements ProviderAdapter {

    @Override
    public String systemRoleAdvice() {
        return "在提示词开头用自然语言描述角色，Gemini 对叙述式角色定义响应最佳。";
    }

    @Override
    public String outputFormatAdvice() {
        return "用示例（few-shot）展示期望格式，Gemini 对示例驱动的格式遵循度最高。";
    }

    @Override
    public String constraintAdvice() {
        return "将约束条件作为独立段落列出，Gemini 更易遵循分段式约束。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.GEMINI;
    }
}
