package com.tishicigongchang.promptfactory.history;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PromptHistoryMapper {
    void insert(PromptHistoryRecord record);
    List<PromptHistoryRecord> findAllByUserId(Long userId);
    PromptHistoryRecord findByIdAndUserId(Long id, Long userId);
    PromptHistoryRecord findLatestByUserId(Long userId);
}
