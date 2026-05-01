package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.llm.LlmRewriteClient;
import com.tishicigongchang.promptfactory.llm.LlmRewriteClientFactory;
import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptRewriter implements PromptRewriter {

    private final ProviderAdapterFactory providerAdapterFactory;
    private final LlmRewriteClientFactory llmRewriteClientFactory;

    public DefaultPromptRewriter(
        ProviderAdapterFactory providerAdapterFactory,
        LlmRewriteClientFactory llmRewriteClientFactory
    ) {
        this.providerAdapterFactory = providerAdapterFactory;
        this.llmRewriteClientFactory = llmRewriteClientFactory;
    }

    @Override
    public String rewrite(OptimizeRequest request, OptimizationAnalysis analysis, OptimizationPlan plan) {
        String context = request.contextNote() == null || request.contextNote().isBlank()
            ? "No additional context"
            : request.contextNote();

        OptimizationMode mode = OptimizationModeResolver.resolve(request);
        ProviderAdapter adapter = providerAdapterFactory.getAdapter(request.targetProvider());
        LlmRewriteClient client = llmRewriteClientFactory.getClient(request.targetProvider());

        return client.rewritePrompt(
            buildSystemPrompt(adapter, analysis, plan, mode, request),
            buildUserPrompt(request, analysis, plan, context, mode)
        );
    }

    private String buildSystemPrompt(ProviderAdapter adapter, OptimizationAnalysis analysis, OptimizationPlan plan, OptimizationMode mode, OptimizeRequest request) {
        String domainInstruction = mode == OptimizationMode.DESIGN
            ? "Rewrite the user's rough prompt into a high-quality prompt for an AI that helps with design work: UI and UX direction, visual systems, layout, information hierarchy, interaction patterns, and design critique.\n"
            + "Default to a product and visual design context, not software implementation, code editing, debugging, or repository-level engineering work, unless the user explicitly asks for those.\n"
            : "Rewrite the user's rough prompt into a high-quality prompt for an AI that helps with coding work: reading code, debugging, editing files, explaining implementation tradeoffs, and verifying changes.\n"
            + "Default to a software engineering context, not product planning, branding, UI design critique, or generic brainstorming, unless the user explicitly asks for those.\n";

        return "You are an expert prompt optimizer for " + (mode == OptimizationMode.DESIGN ? "design assistants" : "coding assistants") + ".\n\n"
            + domainInstruction
            + "Preserve the user's original intent, language preference, and task type as much as possible while making the final prompt more concrete, technical, and execution-oriented.\n"
            + "Prefer a final answer between 1 and 5 paragraphs unless the original prompt clearly needs a longer structured format.\n"
            + "Output only the final optimized prompt. Do not explain your reasoning. Do not wrap the answer in code fences.\n\n"
            + "Input analysis:\n"
            + "- Language: " + analysis.language() + "\n"
            + "- Prompt type: " + analysis.promptType() + "\n"
            + "- Examples present: " + analysis.hasExamples() + "\n"
            + "- Length category: " + analysis.lengthCategory() + "\n"
            + "- Specificity score: " + analysis.specificityScore() + "\n"
            + "- Provider: " + request.targetProvider().name() + "\n"
            + "- Missing elements: " + analysis.missingElements() + "\n"
            + "- Risks: " + analysis.riskFactors() + "\n"
            + "- Optimization goals: " + analysis.optimizationGoals() + "\n"
            + "Target model preferences:\n"
            + "- Role definition: " + adapter.systemRoleAdvice() + "\n"
            + "- Output format: " + adapter.outputFormatAdvice() + "\n"
            + "- Constraint style: " + adapter.constraintAdvice() + "\n"
            + "- Structure tips: " + adapter.structureTips() + "\n"
            + "- Pitfalls to avoid: " + adapter.pitfalls() + "\n\n"
            + "Rewrite strategy: " + plan.rewriteStrategy() + "\n"
            + "Structure decisions: " + plan.structureDecisions() + "\n"
            + "Constraint policy: " + plan.constraintPolicy() + "\n"
            + "Tone policy: " + plan.tonePolicy() + "\n"
            + "Provider adaptation notes: " + plan.providerAdaptationNotes();
    }

    private String buildUserPrompt(OptimizeRequest request, OptimizationAnalysis analysis, OptimizationPlan plan, String context, OptimizationMode mode) {
        String taskInstruction = mode == OptimizationMode.DESIGN
            ? "Please rewrite this into a prompt intended for a design assistant.\n"
            + "Make the result good for UI, UX, visual direction, layout, interaction, brand expression, or design critique.\n"
            + "Prefer concrete design instructions such as audience, product context, visual style, references, constraints, accessibility expectations, and deliverables.\n"
            + "Avoid drifting into repository-level coding, implementation details, or bug-fixing steps unless the original prompt explicitly asks for that.\n\n"
            : "Please rewrite this into a prompt intended for a coding assistant.\n"
            + "Make the result good for code investigation, implementation, bug fixing, refactoring, testing, or explaining code.\n"
            + "Prefer concrete engineering instructions such as repository context, target files or modules when known, expected behavior, constraints, and verification steps.\n"
            + "Avoid drifting into product design, visual design, marketing, or broad strategic advice unless the original prompt explicitly asks for that.\n\n";

        return "Original prompt:\n" + request.rawPrompt() + "\n\n"
            + "Additional context:\n" + context + "\n\n"
            + "Target model:\n" + request.targetProvider().name() + "\n\n"
            + "Optimization mode:\n" + mode.name() + "\n\n"
            + "Requested output should preserve the original intent and user language.\n\n"
            + "Detected prompt type: " + analysis.promptType() + "\n"
            + "Detected language: " + analysis.language() + "\n"
            + "Detected examples: " + analysis.hasExamples() + "\n\n"
            + taskInstruction
            + "Planning reference:\n"
            + "- Rewrite strategy: " + plan.rewriteStrategy() + "\n"
            + "- Structure decisions: " + plan.structureDecisions() + "\n"
            + "- Constraint policy: " + plan.constraintPolicy() + "\n"
            + "- Provider adaptation notes: " + plan.providerAdaptationNotes();
    }
}
