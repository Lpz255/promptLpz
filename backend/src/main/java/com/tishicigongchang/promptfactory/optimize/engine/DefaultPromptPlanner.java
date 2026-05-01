package com.tishicigongchang.promptfactory.optimize.engine;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptPlanner implements PromptPlanner {

    @Override
    public OptimizationPlan plan(OptimizationAnalysis analysis) {
        boolean designMode = analysis.outputType().contains("design-assistant");
        String rewriteStrategy = buildRewriteStrategy(analysis, designMode);
        String structureDecisions = buildStructureDecisions(analysis, designMode);
        String constraintPolicy = buildConstraintPolicy(analysis, designMode);
        String tonePolicy = buildTonePolicy(analysis, designMode);
        String providerNotes = buildProviderNotes(analysis);
        return new OptimizationPlan(rewriteStrategy, structureDecisions, constraintPolicy, tonePolicy, providerNotes);
    }

    private String buildRewriteStrategy(OptimizationAnalysis a, boolean designMode) {
        List<String> parts = new ArrayList<>();

        parts.add(designMode
            ? "rewrite for a design assistant while preserving the user's visual and UX goal"
            : "rewrite for a coding assistant while preserving the user's engineering goal");

        switch (a.promptType()) {
            case QA -> parts.add("preserve the question-answer intent and tighten the scope of the question");
            case CREATIVE -> parts.add("preserve the creative intent but make output expectations concrete");
            case CODING -> parts.add("preserve the implementation intent and add engineering specificity");
            case ANALYSIS -> parts.add("preserve the analytical intent and require structured reasoning");
            case DATA -> parts.add("preserve the transformation intent and specify exact input/output shapes");
            case GENERAL -> parts.add("infer the most likely intent from context and make it explicit");
        }

        if (!a.hasRoleDefinition()) parts.add("inject a clear role definition at the beginning");
        if (!a.hasConstraints()) parts.add("add explicit constraints and boundaries");
        if (!a.hasOutputSpec()) parts.add("specify the expected output format");
        if (a.isVague()) parts.add("replace vague language with precise, actionable instructions");
        if (!a.hasExamples() && a.promptType() != PromptType.QA) parts.add("add an example to anchor the desired behavior");

        if ("SHORT".equals(a.lengthCategory())) {
            parts.add("expand the prompt substantially because the input is very short");
        } else if ("VERY_LONG".equals(a.lengthCategory())) {
            parts.add("compress redundant material and preserve only the essential constraints");
        }

        if (a.specificityScore() >= 8) {
            parts.add("refine and tighten rather than radically restructure");
        }

        return String.join("; ", parts);
    }

    private String buildStructureDecisions(OptimizationAnalysis a, boolean designMode) {
        StringBuilder sb = new StringBuilder();
        if (designMode) {
            sb.append("role - product or user context - concrete design task - visual direction - constraints - deliverable - evaluation criteria");
        } else {
            sb.append("role - codebase context - concrete coding task - constraints - expected deliverable - verification steps");
        }

        if (!a.hasExamples() && (a.promptType() == PromptType.CODING || a.promptType() == PromptType.DATA)) {
            sb.append("; include an input/output example block");
        }
        if (a.promptType() == PromptType.QA) {
            sb.append("; use a question -> answer -> caveats structure");
        }
        if (a.promptType() == PromptType.ANALYSIS) {
            sb.append("; include problem framing -> analysis -> recommendation structure");
        }
        if (a.language() == PromptLanguage.MIXED) {
            sb.append("; unify language to either Chinese or English consistently");
        }
        if (a.isVague()) {
            sb.append("; add concrete examples or references after each vague instruction");
        }

        return sb.toString();
    }

    private String buildConstraintPolicy(OptimizationAnalysis a, boolean designMode) {
        if (a.hasConstraints() && !a.isVague()) {
            return "the original prompt already has constraints - preserve and strengthen them";
        }

        List<String> policies = new ArrayList<>();
        if (designMode) {
            policies.add("be explicit about design goals, audience, constraints, quality bar, and the expected output format");
            if (!a.hasConstraints()) {
                policies.add("add constraints for target platform, accessibility, style boundaries, and what to avoid");
            }
        } else {
            policies.add("be explicit about what code to inspect or change, what not to do, and what result format is expected");
            if (!a.hasConstraints()) {
                policies.add("add constraints for scope of changes, files or modules to touch or avoid, error handling, and testing requirements");
            }
        }
        if (a.hasExamples()) {
            policies.add("keep examples aligned with the constraints so they reinforce, not contradict, the request");
        }
        if (a.isVague()) {
            policies.add("convert all vague directives into concrete, measurable requirements");
        }

        return String.join("; ", policies);
    }

    private String buildTonePolicy(OptimizationAnalysis a, boolean designMode) {
        String base = designMode ? "clear, intentional, design-oriented" : "concise, technical, implementation-oriented";
        if ("SHORT".equals(a.lengthCategory())) {
            return base + " - expand slightly because the input is terse";
        }
        if ("VERY_LONG".equals(a.lengthCategory())) {
            return base + " - compress and de-duplicate because the input is lengthy";
        }
        if (a.specificityScore() >= 8) {
            return base + " - keep close to the original style because the prompt is already specific";
        }
        return base;
    }

    private String buildProviderNotes(OptimizationAnalysis a) {
        List<String> notes = new ArrayList<>();
        if (!a.hasRoleDefinition()) notes.add("no role detected - emphasize role advice");
        if (!a.hasOutputSpec()) notes.add("no output format detected - emphasize format advice");
        if (!a.hasConstraints()) notes.add("no constraints detected - emphasize constraint advice");
        if (a.hasExamples()) notes.add("examples already exist - preserve their structure and style");
        if (a.language() == PromptLanguage.MIXED) notes.add("mixed language detected - prefer the provider's strongest language mode");
        if (notes.isEmpty()) notes.add("apply provider-specific formatting preferences as a polish step");
        return String.join("; ", notes);
    }
}
