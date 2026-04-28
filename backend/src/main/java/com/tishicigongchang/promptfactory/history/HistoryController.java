package com.tishicigongchang.promptfactory.history;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public List<PromptHistoryRecord> list(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return historyService.listByUserId(userId);
    }

    @GetMapping("/{id}")
    public PromptHistoryRecord detail(@PathVariable Long id, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return historyService.getByIdAndUserId(id, userId);
    }
}
