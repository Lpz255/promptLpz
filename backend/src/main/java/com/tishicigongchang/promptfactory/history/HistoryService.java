package com.tishicigongchang.promptfactory.history;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class HistoryService {

    private final PromptHistoryMapper promptHistoryMapper;

    public HistoryService(PromptHistoryMapper promptHistoryMapper) {
        this.promptHistoryMapper = promptHistoryMapper;
    }

    public List<PromptHistoryRecord> listByUserId(Long userId) {
        return promptHistoryMapper.findAllByUserId(userId);
    }

    public PromptHistoryRecord getByIdAndUserId(Long id, Long userId) {
        PromptHistoryRecord record = promptHistoryMapper.findByIdAndUserId(id, userId);
        if (record == null) {
            throw new IllegalArgumentException("历史记录不存在或无权访问");
        }
        return record;
    }
}
