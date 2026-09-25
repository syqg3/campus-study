package com.campus.study.module.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.study.common.BizException;
import com.campus.study.module.ai.client.ModelClient;
import com.campus.study.module.ai.dto.AiAskRequest;
import com.campus.study.module.ai.entity.AiChatRecord;
import com.campus.study.module.ai.mapper.AiChatRecordMapper;
import com.campus.study.module.ai.service.AiChatService;
import com.campus.study.module.ai.vo.AiAnswerVO;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.mapper.StudyMaterialMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiChatServiceImpl implements AiChatService {

    private static final String SYSTEM_PROMPT =
            "你是「校园智学助手」的课程答疑老师。请结合本校课程教材与考纲，给出分点讲解、一个例题和易错点提醒，回答控制在 400 字以内。";

    private final AiChatRecordMapper chatRecordMapper;
    private final StudyMaterialMapper materialMapper;
    private final ModelClient modelClient;

    @Override
    public AiAnswerVO ask(Long userId, AiAskRequest request) {
        long start = System.currentTimeMillis();
        List<StudyMaterial> related = materialMapper.selectList(new LambdaQueryWrapper<StudyMaterial>()
                .eq(StudyMaterial::getStatus, 1)
                .eq(request.getCourseId() != null, StudyMaterial::getCourseId, request.getCourseId())
                .orderByDesc(StudyMaterial::getViewCount)
                .last("limit 3"));
        List<String> context = related.stream()
                .map(m -> m.getTitle() + "（¥" + m.getPrice() + "）")
                .collect(Collectors.toList());

        String answer;
        try {
            answer = modelClient.chat(SYSTEM_PROMPT, request.getQuestion(), context);
        } catch (RuntimeException e) {
            throw new BizException(5001, "AI 服务响应超时，请稍后重试");
        }
        int responseMs = (int) (System.currentTimeMillis() - start);

        AiChatRecord record = new AiChatRecord();
        record.setUserId(userId);
        record.setCourseId(request.getCourseId());
        record.setQuestion(request.getQuestion());
        record.setAnswer(answer);
        record.setCitedMaterials(related.stream()
                .map(m -> String.valueOf(m.getMaterialId()))
                .collect(Collectors.joining(",", "[", "]")));
        record.setResponseMs(responseMs);
        record.setFeedback(0);
        chatRecordMapper.insert(record);

        return new AiAnswerVO(record.getChatId(), answer, responseMs, context);
    }

    @Override
    public Page<AiChatRecord> pageHistory(Long userId, long page, long size) {
        return chatRecordMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<AiChatRecord>()
                        .eq(AiChatRecord::getUserId, userId)
                        .orderByDesc(AiChatRecord::getCreatedAt));
    }

    @Override
    public boolean updateFeedback(Long userId, Long chatId, Integer feedback) {
        AiChatRecord record = chatRecordMapper.selectById(chatId);
        if (record == null || !record.getUserId().equals(userId)) {
            return false;
        }
        record.setFeedback(feedback);
        return chatRecordMapper.updateById(record) > 0;
    }
}
