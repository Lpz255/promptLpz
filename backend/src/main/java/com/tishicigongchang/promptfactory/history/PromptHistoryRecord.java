package com.tishicigongchang.promptfactory.history;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.time.LocalDateTime;

public record PromptHistoryRecord(
    Long id,
    Long userId,
    ProviderTarget targetProvider,
    OptimizationMode optimizationMode,
    String rawPrompt,
    String finalPrompt,
    String optimizationMeta,
    LocalDateTime createdAt
) {}
