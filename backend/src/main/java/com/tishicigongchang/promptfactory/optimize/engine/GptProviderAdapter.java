package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GptProviderAdapter implements ProviderAdapter {

    @Override
    public String systemRoleAdvice() {
        return "在 system 消息中明确角色，GPT 对指令式 system prompt 响应最佳。角色定义放在最前面，用一两句话概括。";
    }

    @Override
    public String outputFormatAdvice() {
        return "明确指定输出格式，如 JSON schema 或 markdown 结构，GPT 习惯遵循明确格式指令。"
             + "可以用 'Output in the following format:' 然后给出模板或示例。";
    }

    @Override
    public String constraintAdvice() {
        return "使用「必须」「不要」等强约束词，GPT 对否定指令的遵循度较高。"
             + "将最重要的约束放在指令的开头或结尾（首因效应/近因效应），GPT 对这些位置的约束更敏感。";
    }

    @Override
    public String structureTips() {
        return "GPT 对 markdown 格式的分段响应好：用 ## 标题分段、用编号列表列步骤、用引用块或代码块隔离示例。"
             + "在长提示词中，每段用明确的标记开头（如 '## Task'、'## Constraints'、'## Output Format'）。"
             + "可以在提示词末尾用 'Let's think step by step' 引导推理。";
    }

    @Override
    public String pitfalls() {
        return "避免模糊的双重否定（GPT 可能误解）。避免在 system prompt 中放过多内容，"
             + "GPT 对简短、直接的 system 指令遵循度更高。不要假设 GPT 会记住很长的上下文末尾的细节，"
             + "关键约束最好重复出现在相关段落。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.GPT;
    }
}
