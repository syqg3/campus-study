package com.campus.study.module.ai.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.study.module.ai.dto.AiAskRequest;
import com.campus.study.module.ai.entity.AiChatRecord;
import com.campus.study.module.ai.vo.AiAnswerVO;

public interface AiChatService {

    AiAnswerVO ask(Long userId, AiAskRequest request);

    Page<AiChatRecord> pageHistory(Long userId, long page, long size);

    boolean updateFeedback(Long userId, Long chatId, Integer feedback);
}
