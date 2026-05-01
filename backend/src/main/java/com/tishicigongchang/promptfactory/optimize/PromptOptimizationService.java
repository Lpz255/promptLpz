package com.tishicigongchang.promptfactory.optimize;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tishicigongchang.promptfactory.history.PromptHistoryMapper;
import com.tishicigongchang.promptfactory.history.PromptHistoryRecord;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import com.tishicigongchang.promptfactory.optimize.engine.DefaultOptimizationEngine;
import com.tishicigongchang.promptfactory.optimize.engine.OptimizationModeResolver;
import com.tishicigongchang.promptfactory.optimize.engine.OptimizationResult;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class PromptOptimizationService {

    private final PromptHistoryMapper promptHistoryMapper;
    private final DefaultOptimizationEngine optimizationEngine;
    private final ObjectMapper objectMapper;

    public PromptOptimizationService(
        PromptHistoryMapper promptHistoryMapper,
        DefaultOptimizationEngine optimizationEngine,
        ObjectMapper objectMapper
    ) {
        this.promptHistoryMapper = promptHistoryMapper;
        this.optimizationEngine = optimizationEngine;
        this.objectMapper = objectMapper;
    }

    public OptimizeResponse optimize(Long userId, OptimizeRequest request) {
        OptimizationResult result = optimizationEngine.optimizeWithMeta(request);

        OptimizationMode mode = OptimizationModeResolver.resolve(request);
        String metaJson = serializeMeta(result.meta());

        promptHistoryMapper.insert(new PromptHistoryRecord(
            null, userId, request.targetProvider(), mode,
            request.rawPrompt(), result.finalPrompt(), metaJson, null
        ));

        PromptHistoryRecord saved = promptHistoryMapper.findLatestByUserId(userId);
        return new OptimizeResponse(
            saved == null ? null : saved.id(),
            request.rawPrompt(),
            result.finalPrompt(),
            request.targetProvider(),
            mode,
            "SUCCEEDED",
            result.meta()
        );
    }

    private String serializeMeta(Map<String, Object> meta) {
        try {
            return objectMapper.writeValueAsString(meta);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
