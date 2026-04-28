package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

public interface OptimizationEngine {
    String optimize(OptimizeRequest request);
}
