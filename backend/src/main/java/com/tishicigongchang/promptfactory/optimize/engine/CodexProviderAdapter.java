package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class CodexProviderAdapter implements ProviderAdapter {

    @Override
    public String systemRoleAdvice() {
        return "使用清晰、直接、工程化的角色定义。Codex 更适合简洁而具体的任务说明，避免过长的包装语言。";
    }

    @Override
    public String outputFormatAdvice() {
        return "优先使用结构化输出，例如分点说明、代码块、变更清单或步骤列表。";
    }

    @Override
    public String constraintAdvice() {
        return "明确说明允许修改的范围、必须保留的内容和验证要求，避免模糊边界。";
    }

    @Override
    public String structureTips() {
        return "建议使用 Role / Task / Constraints / Output / Verification 这样的短分段结构，便于模型快速抓住重点。";
    }

    @Override
    public String pitfalls() {
        return "避免过度冗长或过度风格化的提示词；Codex 更偏好直接、任务导向、可执行的表达。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.CODEX;
    }
}
