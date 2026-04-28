package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.llm.OpenAiCompatibleResponsesClient;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptRewriter implements PromptRewriter {

    private final ProviderAdapterFactory providerAdapterFactory;
    private final OpenAiCompatibleResponsesClient openAiCompatibleResponsesClient;

    @Autowired
    public DefaultPromptRewriter(
            ProviderAdapterFactory providerAdapterFactory,
            @Nullable OpenAiCompatibleResponsesClient openAiCompatibleResponsesClient
    ) {
        this.providerAdapterFactory = providerAdapterFactory;
        this.openAiCompatibleResponsesClient = openAiCompatibleResponsesClient;
    }

    @Override
    public String rewrite(OptimizeRequest request, OptimizationPlan plan) {
        String context = request.contextNote() == null || request.contextNote().isBlank()
                ? "无额外背景"
                : request.contextNote();
        ProviderAdapter adapter = providerAdapterFactory.getAdapter(request.targetProvider());

        if (request.targetProvider() == ProviderTarget.GPT && openAiCompatibleResponsesClient != null) {
            try {
                return openAiCompatibleResponsesClient.rewritePrompt(
                        buildSystemPrompt(adapter, plan),
                        buildUserPrompt(request, plan, context)
                );
            } catch (Exception ignored) {
                return buildFallbackPrompt(request, plan, adapter, context);
            }
        }

        return buildFallbackPrompt(request, plan, adapter, context);
    }

    private String buildSystemPrompt(ProviderAdapter adapter, OptimizationPlan plan) {
        return "你是一个专业的提示词优化专家。\n\n"
                + "你的任务是把用户输入重写为一份可直接用于目标模型的高质量提示词。\n"
                + "只输出最终优化后的提示词，不要解释，不要列出分析过程，不要使用代码块。\n\n"
                + "目标模型偏好：\n"
                + "- 角色定义：" + adapter.systemRoleAdvice() + "\n"
                + "- 输出格式：" + adapter.outputFormatAdvice() + "\n"
                + "- 约束方式：" + adapter.constraintAdvice() + "\n\n"
                + "重写策略：" + plan.rewriteStrategy() + "\n"
                + "结构决策：" + plan.structureDecisions() + "\n"
                + "约束策略：" + plan.constraintPolicy() + "\n"
                + "语气策略：" + plan.tonePolicy();
    }

    private String buildUserPrompt(OptimizeRequest request, OptimizationPlan plan, String context) {
        return "原始提示词：\n"
                + request.rawPrompt() + "\n\n"
                + "补充背景：\n"
                + context + "\n\n"
                + "目标模型：" + request.targetProvider().name() + "\n\n"
                + "请根据以上信息输出一版完整、可直接使用的优化提示词。\n"
                + "要求：保持核心意图不变，补足角色、上下文、约束和输出要求，避免冗余。\n\n"
                + "内部规划参考：\n"
                + "- 重写策略：" + plan.rewriteStrategy() + "\n"
                + "- 结构决策：" + plan.structureDecisions() + "\n"
                + "- 约束策略：" + plan.constraintPolicy();
    }

    private String buildFallbackPrompt(OptimizeRequest request, OptimizationPlan plan, ProviderAdapter adapter, String context) {
        return "你是一个专业AI助手。\n\n"
                + "任务：" + request.rawPrompt() + "\n\n"
                + "背景：" + context + "\n\n"
                + "执行要求：按清晰步骤完成任务，补足必要上下文，不要偏题。\n\n"
                + "输出要求：结果结构清晰，直接可用。\n\n"
                + "目标模型偏好：" + plan.providerAdaptationNotes() + "\n\n"
                + "模型适配建议：\n"
                + "- 角色定义：" + adapter.systemRoleAdvice() + "\n"
                + "- 输出格式：" + adapter.outputFormatAdvice() + "\n"
                + "- 约束方式：" + adapter.constraintAdvice();
    }
}
