package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.OptimizationMode;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;

public final class OptimizationModeResolver {

    private OptimizationModeResolver() {
    }

    public static OptimizationMode resolve(OptimizeRequest request) {
        return request.optimizationMode() == null ? OptimizationMode.CODING : request.optimizationMode();
    }
}
