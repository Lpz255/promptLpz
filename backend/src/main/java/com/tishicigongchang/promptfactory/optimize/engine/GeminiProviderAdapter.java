package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import org.springframework.stereotype.Component;

@Component
public class GeminiProviderAdapter implements ProviderAdapter {

    @Override
    public String systemRoleAdvice() {
        return "在提示词开头用自然语言描述角色，Gemini 对叙述式角色定义响应最佳。"
             + "用 'You are a ...' 的自然句子来定义角色，比结构化标签更有效。";
    }

    @Override
    public String outputFormatAdvice() {
        return "用示例（few-shot）展示期望格式，Gemini 对示例驱动的格式遵循度最高。"
             + "给出 1-2 个输入输出对的比例，比纯文字描述格式更有效。";
    }

    @Override
    public String constraintAdvice() {
        return "将约束条件作为独立段落列出，Gemini 更易遵循分段式约束。"
             + "每条约束独占一行，用 '•' 或数字编号开头，比嵌在段落中的约束更可靠。";
    }

    @Override
    public String structureTips() {
        return "Gemini 喜欢清晰的段落分隔：每段之间留空行，用简短的段落标题引导内容。"
             + "在提示词中提供示例（few-shot）对 Gemini 效果显著，尤其是格式类任务。"
             + "可以在提示词最后用 'Important reminders' 段落重申关键约束。";
    }

    @Override
    public String pitfalls() {
        return "避免过度使用 XML 标签（Gemini 对标签结构的遵循不如 Claude）。"
             + "避免在一段话中堆砌多个指令，Gemini 对分段清晰的指令遵循更好。"
             + "不要省略示例——Gemini 从 few-shot 示例中学习格式的能力比从描述中学习更强。";
    }

    public ProviderTarget provider() {
        return ProviderTarget.GEMINI;
    }
}
