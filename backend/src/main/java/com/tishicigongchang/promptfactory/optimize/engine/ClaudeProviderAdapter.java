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
        return "使用 markdown 格式输出，善用标题、列表、代码块组织内容。Claude 擅长结构化长文输出。";
    }

    @Override
    public String constraintAdvice() {
        return "将约束条件放在 <constraints> 标签内，Claude 会严格遵循标签内的限制。用 <rules> 标签定义硬性规则效果也很好。";
    }

    @Override
    public String structureTips() {
        return "Claude 对 XML 标签结构敏感：用 <context> 包裹背景、<task> 定义任务、<rules> 列规则、<examples> 给示例、<output> 指定输出格式。"
             + "长且复杂的提示词建议用标签分段，Claude 会更准确地遵循各段指令。";
    }

    @Override
    public String pitfalls() {
        return "避免使用过多否定句式（Claude 对正面指令遵循度更高）。避免过于笼统的 'be helpful' 指令，"
             + "Claude 默认就会这样做。不要混用多种结构格式（如同时用 XML 标签和 Markdown 标题分段），选一种保持一致。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.CLAUDE;
    }
}
