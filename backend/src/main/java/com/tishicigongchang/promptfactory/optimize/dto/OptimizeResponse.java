package com.tishicigongchang.promptfactory.optimize.dto;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;

public record OptimizeResponse(Long requestId, String finalPrompt, ProviderTarget targetProvider, String status) {}
