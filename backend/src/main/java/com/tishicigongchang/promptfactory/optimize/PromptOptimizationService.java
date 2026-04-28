package com.tishicigongchang.promptfactory.optimize;

import com.tishicigongchang.promptfactory.history.PromptHistoryMapper;
import com.tishicigongchang.promptfactory.history.PromptHistoryRecord;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import com.tishicigongchang.promptfactory.optimize.engine.OptimizationEngine;
import org.springframework.stereotype.Service;

@Service
public class PromptOptimizationService {

    private final PromptHistoryMapper promptHistoryMapper;
    private final OptimizationEngine optimizationEngine;

    public PromptOptimizationService(PromptHistoryMapper promptHistoryMapper, OptimizationEngine optimizationEngine) {
        this.promptHistoryMapper = promptHistoryMapper;
        this.optimizationEngine = optimizationEngine;
    }

    public OptimizeResponse optimize(Long userId, OptimizeRequest request) {
        String finalPrompt = optimizationEngine.optimize(request);
        promptHistoryMapper.insert(new PromptHistoryRecord(null, userId, request.targetProvider(), finalPrompt, null));
        PromptHistoryRecord saved = promptHistoryMapper.findLatestByUserId(userId);
        return new OptimizeResponse(saved == null ? null : saved.id(), finalPrompt, request.targetProvider(), "SUCCEEDED");
    }
}
