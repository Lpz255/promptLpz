package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class DefaultPromptAnalyzer implements PromptAnalyzer {

    private static final Set<String> ROLE_KEYWORDS = Set.of(
        "角色", "作为", "你是", "扮演", "身份",
        "act as", "you are", "role", "expert", "specialist", "assistant", "assume", "pretend", "profession"
    );

    private static final Set<String> CONSTRAINT_KEYWORDS = Set.of(
        "必须", "不要", "禁止", "只能", "不可", "避免", "限制", "确保", "不允许", "注意",
        "must", "never", "avoid", "do not", "don't", "only", "ensure", "require", "except", "unless", "constraint"
    );

    private static final Set<String> OUTPUT_KEYWORDS = Set.of(
        "格式", "输出", "返回", "列表", "表格", "步骤", "要点", "模板", "结构化",
        "format", "output", "return", "list", "table", "step", "bullet", "summary", "template", "schema", "structured"
    );

    private static final Set<String> CONTEXT_KEYWORDS = Set.of(
        "背景", "场景", "上下文", "环境", "项目", "系统", "产品", "用户", "业务", "应用", "平台", "框架", "技术栈",
        "context", "background", "scenario", "project", "system", "product", "user", "stack"
    );

    private static final Set<String> VAGUE_PHRASES = Set.of(
        "更好", "改进", "合适", "适当", "一些", "相关", "类似", "大概",
        "相关的东西", "什么的", "之类的",
        "improve", "some", "nice", "good", "appropriate", "etc", "stuff", "things"
    );

    private static final Set<String> QA_KEYWORDS = Set.of(
        "什么是", "为什么", "怎么", "如何", "哪些", "区别", "原因", "解释",
        "what is", "why", "how to", "how do", "explain", "difference", "compare", "which"
    );

    private static final Set<String> CREATIVE_KEYWORDS = Set.of(
        "写", "撰写", "创作", "生成", "起草", "编", "故事", "文案", "文章", "邮件", "报告",
        "write", "create", "generate", "draft", "compose", "story", "copy", "article", "email", "report"
    );

    private static final Set<String> ANALYSIS_KEYWORDS = Set.of(
        "分析", "评估", "比较", "审查", "检查", "评价", "优缺点",
        "analyze", "evaluate", "compare", "review", "assess", "critique", "pros and cons", "tradeoff"
    );

    private static final Set<String> DATA_KEYWORDS = Set.of(
        "提取", "转换", "整理", "分类", "汇总", "格式化", "解析", "导出",
        "extract", "transform", "parse", "convert", "classify", "summarize", "format", "export"
    );

    private static final Pattern EXAMPLE_PATTERN = Pattern.compile(
        "(?i)(示例|例子|范例|例如|比如|sample|example|for instance|e\\.g\\.|如：|例：|例1|示例1|Q:|Input:|Output:)"
    );
    private static final Pattern FENCE_PATTERN = Pattern.compile("```");
    private static final Pattern CJK_PATTERN = Pattern.compile("[\\u4e00-\\u9fff\\u3400-\\u4dbf]");
    private static final Pattern LATIN_PATTERN = Pattern.compile("[a-zA-Z]");

    @Override
    public OptimizationAnalysis analyze(OptimizeRequest request) {
        String rawPrompt = request.rawPrompt();
        String lower = rawPrompt.toLowerCase();
        OptimizationMode mode = OptimizationModeResolver.resolve(request);
        boolean designMode = mode == OptimizationMode.DESIGN;

        boolean hasRole = containsAny(lower, ROLE_KEYWORDS);
        boolean hasConstraints = containsAny(lower, CONSTRAINT_KEYWORDS);
        boolean hasOutput = containsAny(lower, OUTPUT_KEYWORDS);
        boolean hasContext = containsAny(lower, CONTEXT_KEYWORDS);
        boolean hasExamples = detectExamples(rawPrompt);
        boolean isVague = detectVagueness(rawPrompt, lower);
        PromptLanguage language = detectLanguage(rawPrompt);
        PromptType promptType = classifyPromptType(lower, designMode);
        String lengthCategory = categorizeLength(rawPrompt.length());

        int score = 0;
        score += hasRole ? 2 : 0;
        score += hasConstraints ? 2 : 0;
        score += hasOutput ? 2 : 0;
        score += hasContext ? 1 : 0;
        score += hasExamples ? 1 : 0;
        score += rawPrompt.length() >= 50 ? 1 : 0;
        score += rawPrompt.length() >= 150 ? 1 : 0;
        score += isVague ? -2 : 1;
        score = Math.max(0, Math.min(10, score));

        List<String> missing = new ArrayList<>();
        if (!hasRole) missing.add("role definition");
        if (!hasConstraints) missing.add("explicit constraints");
        if (!hasOutput) missing.add("output format specification");
        if (!hasContext && rawPrompt.length() < 100) missing.add("sufficient context or background");
        if (!hasExamples && promptType != PromptType.QA) missing.add("concrete examples");
        if (isVague) missing.add("concrete specifics (vague language detected)");

        List<String> risks = new ArrayList<>();
        if (isVague) risks.add("prompt contains vague language that may lead to unfocused output");
        if (rawPrompt.length() < 20) risks.add("prompt is very short and likely underspecified");
        if (!hasRole && !hasConstraints && !hasOutput) risks.add("prompt lacks structure: no role, constraints, or output spec");
        if (rawPrompt.length() > 5000) risks.add("prompt is very long - consider whether all content is necessary");
        if (language == PromptLanguage.MIXED) risks.add("mixed Chinese/English may confuse model - consider unifying language");
        if (!hasExamples && (promptType == PromptType.CODING || promptType == PromptType.DATA)) {
            risks.add("coding/data prompts benefit from examples - consider adding input/output samples");
        }

        List<String> goals = new ArrayList<>();
        if (!hasRole) goals.add("add a clear role definition");
        if (!hasConstraints) goals.add("add explicit constraints and boundaries");
        if (!hasOutput) goals.add("specify desired output format");
        if (isVague) goals.add("replace vague language with concrete instructions");
        if (!hasExamples && promptType != PromptType.QA) goals.add("add concrete examples to illustrate expected behavior");
        if (rawPrompt.length() < 50) goals.add("expand with more detail and specificity");
        if (language == PromptLanguage.MIXED) goals.add("unify the output language for consistency");
        if (goals.isEmpty()) goals.add("refine and tighten the existing well-structured prompt");

        return new OptimizationAnalysis(
            rawPrompt,
            designMode ? "design-assistant prompt" : "coding-assistant prompt",
            missing.isEmpty() ? "none detected" : String.join(", ", missing),
            risks.isEmpty() ? "none detected" : String.join("; ", risks),
            String.join(", ", goals),
            request.targetProvider().name() + (designMode ? " design assistant" : " coding assistant"),
            hasRole,
            hasConstraints,
            hasOutput,
            hasContext,
            isVague,
            score,
            language,
            promptType,
            hasExamples,
            lengthCategory
        );
    }

    private boolean containsAny(String text, Set<String> keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) return true;
        }
        return false;
    }

    private boolean detectExamples(String text) {
        return EXAMPLE_PATTERN.matcher(text).find() || FENCE_PATTERN.matcher(text).find();
    }

    private PromptLanguage detectLanguage(String text) {
        boolean hasCjk = CJK_PATTERN.matcher(text).find();
        boolean hasLatin = LATIN_PATTERN.matcher(text).find();
        if (hasCjk && hasLatin) return PromptLanguage.MIXED;
        if (hasCjk) return PromptLanguage.CHINESE;
        return PromptLanguage.ENGLISH;
    }

    private PromptType classifyPromptType(String lower, boolean designMode) {
        if (containsAny(lower, QA_KEYWORDS)) return PromptType.QA;
        if (containsAny(lower, DATA_KEYWORDS)) return PromptType.DATA;
        if (containsAny(lower, ANALYSIS_KEYWORDS)) return PromptType.ANALYSIS;
        if (containsAny(lower, CREATIVE_KEYWORDS) || designMode) return PromptType.CREATIVE;
        if (containsAny(lower, Set.of("代码", "bug", "调试", "重构", "实现", "函数", "类", "接口", "repository", "code", "debug", "refactor", "implement"))) {
            return PromptType.CODING;
        }
        return PromptType.GENERAL;
    }

    private String categorizeLength(int length) {
        if (length < 50) return "SHORT";
        if (length < 300) return "MEDIUM";
        if (length < 1500) return "LONG";
        return "VERY_LONG";
    }

    private boolean detectVagueness(String rawPrompt, String lower) {
        boolean vagueWord = containsAny(lower, VAGUE_PHRASES);
        if (!vagueWord) {
            return false;
        }
        if (lower.contains("优化代码") || lower.contains("优化查询") || lower.contains("优化性能") || lower.contains("优化算法")) {
            return false;
        }
        if (lower.contains("更好地") && (lower.contains("输出") || lower.contains("格式") || lower.contains("结构"))) {
            return false;
        }
        return true;
    }
}
