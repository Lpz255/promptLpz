package com.tishicigongchang.promptfactory.optimize;

import com.tishicigongchang.promptfactory.optimize.dto.OptimizeRequest;
import com.tishicigongchang.promptfactory.optimize.dto.OptimizeResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/optimize")
public class OptimizeController {

    private static final Logger log = LoggerFactory.getLogger(OptimizeController.class);

    private final PromptOptimizationService promptOptimizationService;

    public OptimizeController(PromptOptimizationService promptOptimizationService) {
        this.promptOptimizationService = promptOptimizationService;
    }

    @PostMapping
    public OptimizeResponse optimize(@Valid @RequestBody OptimizeRequest request, Authentication authentication) {
        try {
            Long userId = (Long) authentication.getPrincipal();
            return promptOptimizationService.optimize(userId, request);
        } catch (Exception ex) {
            log.error("Optimize request failed for provider={} mode={}", request.targetProvider(), request.optimizationMode(), ex);
            throw ex;
        }
    }
}
