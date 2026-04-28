package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GptProviderAdapter implements ProviderAdapter {

    @Override
    public String systemRoleAdvice() {
        return "在 system 消息中明确角色，GPT 对指令式 system prompt 响应最佳。";
    }

    @Override
    public String outputFormatAdvice() {
        return "明确指定输出格式，如 JSON schema 或 markdown 结构，GPT 习惯遵循明确格式指令。";
    }

    @Override
    public String constraintAdvice() {
        return "使用「必须」「不要」等强约束词，GPT 对否定指令的遵循度较高。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.GPT;
    }
}
