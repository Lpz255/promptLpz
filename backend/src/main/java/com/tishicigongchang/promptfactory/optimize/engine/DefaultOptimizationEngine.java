package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DefaultOptimizationEngine implements OptimizationEngine {

    private final PromptAnalyzer analyzer;
    private final PromptPlanner planner;
    private final PromptRewriter rewriter;
    private final PromptPolisher polisher;

    public DefaultOptimizationEngine(
        PromptAnalyzer analyzer,
        PromptPlanner planner,
        PromptRewriter rewriter,
        PromptPolisher polisher
    ) {
        this.analyzer = analyzer;
        this.planner = planner;
        this.rewriter = rewriter;
        this.polisher = polisher;
    }

    @Override
    public String optimize(OptimizeRequest request) {
        OptimizationResult result = optimizeWithMeta(request);
        return result.finalPrompt();
    }

    public OptimizationResult optimizeWithMeta(OptimizeRequest request) {
        List<String> changes = new ArrayList<>();
        boolean analysisDegraded = false;
        boolean planDegraded = false;

        // Step 1: Analyze
        OptimizationAnalysis analysis;
        try {
            analysis = analyzer.analyze(request);
            if (!analysis.hasRoleDefinition()) changes.add("added role definition");
            if (!analysis.hasConstraints()) changes.add("added explicit constraints");
            if (!analysis.hasOutputSpec()) changes.add("added output format specification");
            if (analysis.isVague()) changes.add("replaced vague language with concrete instructions");
            if (analysis.specificityScore() <= 3) changes.add("expanded underspecified prompt with more detail");
        } catch (Exception ex) {
            analysisDegraded = true;
            OptimizationMode mode = OptimizationModeResolver.resolve(request);
            analysis = new OptimizationAnalysis(
                request.rawPrompt(),
                mode == OptimizationMode.DESIGN ? "design-assistant prompt" : "coding-assistant prompt",
                "role,constraints,output format",
                "analysis degraded due to error",
                "make the prompt clearer and more structured",
                request.targetProvider().name(),
                false, false, false, false, false, 0,
                PromptLanguage.ENGLISH,
                mode == OptimizationMode.DESIGN ? PromptType.CREATIVE : PromptType.CODING,
                false,
                "UNKNOWN"
            );
        }

        // Step 2: Plan
        OptimizationPlan plan;
        try {
            plan = planner.plan(analysis);
        } catch (Exception ex) {
            planDegraded = true;
            boolean designMode = analysis.outputType().contains("design-assistant");
            plan = new OptimizationPlan(
                designMode
                    ? "rewrite for a design assistant, preserving the user's goal while making design intent, visual direction, constraints, and deliverables explicit"
                    : "rewrite for a coding assistant, preserving the user's goal while making code tasks, context, constraints, and verification explicit",
                designMode
                    ? "role - product or user context - concrete design task - visual direction - constraints - expected deliverable - evaluation criteria"
                    : "role - codebase context - concrete coding task - constraints - expected deliverable - verification",
                "be explicit about goals, constraints, and expected output format",
                designMode ? "clear, intentional, design-oriented" : "concise, technical, implementation-oriented",
                analysis.providerHints()
            );
        }

        // Step 3: Rewrite
        String rewritten;
        try {
            rewritten = rewriter.rewrite(request, analysis, plan);
        } catch (Exception ex) {
            // LLM rewrite failed — return a structured fallback based on analysis
            rewritten = buildFallbackPrompt(request, analysis, plan);
            changes.add("LLM rewrite failed — used rule-based fallback");
        }

        // Step 4: Polish
        String polished;
        try {
            polished = polisher.polish(rewritten);
        } catch (Exception ex) {
            polished = rewritten;
        }

        // Build metadata
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("specificityScore", analysis.specificityScore());
        meta.put("changes", changes.isEmpty() ? List.of("refined and tightened the existing well-structured prompt") : changes);
        if (analysisDegraded) meta.put("analysisDegraded", true);
        if (planDegraded) meta.put("planDegraded", true);

        return new OptimizationResult(polished, meta);
    }

    /** Rule-based fallback when LLM is unavailable — builds a structured prompt from analysis. */
    private String buildFallbackPrompt(OptimizeRequest request, OptimizationAnalysis analysis, OptimizationPlan plan) {
        StringBuilder sb = new StringBuilder();
        boolean designMode = analysis.outputType().contains("design-assistant");

        // Role
        sb.append("## Role\n");
        sb.append(designMode ? "You are an expert design assistant." : "You are an expert coding assistant.").append("\n\n");

        // Context
        sb.append("## Context\n");
        if (request.contextNote() != null && !request.contextNote().isBlank()) {
            sb.append(request.contextNote()).append("\n\n");
        } else {
            sb.append("No additional context provided.\n\n");
        }

        // Task
        sb.append("## Task\n");
        sb.append(request.rawPrompt()).append("\n\n");

        // Constraints (if missing in original)
        if (!analysis.hasConstraints()) {
            sb.append("## Constraints\n");
            sb.append(designMode
                ? "- Stay within the described visual direction and product context\n- Consider accessibility and usability\n- Avoid unrelated implementation details\n"
                : "- Only modify code relevant to the described task\n- Do not make unrelated changes\n- Preserve existing functionality and tests\n");
            sb.append("\n");
        }

        // Output format
        if (!analysis.hasOutputSpec()) {
            sb.append("## Expected Output\n");
            sb.append(designMode
                ? "- Provide a clear design direction with rationale\n- Include specific visual recommendations\n- Describe the expected deliverable format\n"
                : "- Describe the changes made and why\n- Include relevant code snippets\n- Explain how to verify the result\n");
        }

        if (analysis.hasExamples()) {
            sb.append("\n## Examples\n");
            sb.append("Preserve the original examples and keep their structure consistent.\n");
        }

        if (analysis.language() == PromptLanguage.MIXED) {
            sb.append("\n## Language\n");
            sb.append("Use one language consistently; do not mix Chinese and English unless the original prompt does so intentionally.\n");
        }

        return sb.toString();
    }
}
