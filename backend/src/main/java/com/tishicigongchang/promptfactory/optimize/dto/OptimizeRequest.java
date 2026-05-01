package com.tishicigongchang.promptfactory.optimize.dto;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OptimizeRequest(
    @NotBlank @Size(max = 12000) String rawPrompt,
    @Size(max = 4000) String contextNote,
    @NotNull ProviderTarget targetProvider,
    OptimizationMode optimizationMode
) {}
