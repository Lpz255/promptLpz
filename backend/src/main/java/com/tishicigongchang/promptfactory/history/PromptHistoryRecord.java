package com.tishicigongchang.promptfactory.history;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.time.LocalDateTime;

public record PromptHistoryRecord(
    Long id,
    Long userId,
    ProviderTarget targetProvider,
    String finalPrompt,
    LocalDateTime createdAt
) {}
