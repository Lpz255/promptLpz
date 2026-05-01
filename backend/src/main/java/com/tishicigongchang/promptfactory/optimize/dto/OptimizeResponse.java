package com.tishicigongchang.promptfactory.optimize.dto;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.util.Map;

public record OptimizeResponse(
    Long requestId,
    String rawPrompt,
    String finalPrompt,
    ProviderTarget targetProvider,
    OptimizationMode optimizationMode,
    String status,
    Map<String, Object> meta
) {}
