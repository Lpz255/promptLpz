package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class ClaudeProviderAdapter implements ProviderAdapter {

    @Override
    public String systemRoleAdvice() {
        return "使用 <role> 标签明确角色定义，Claude 对 XML 标签结构化指令响应最佳。";
    }

    @Override
    public String outputFormatAdvice() {
        return "使用 markdown 格式输出，善用标题、列表、代码块组织内容。";
    }

    @Override
    public String constraintAdvice() {
        return "将约束条件放在 <constraints> 标签内，Claude 会严格遵循标签内的限制。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.CLAUDE;
    }
}
