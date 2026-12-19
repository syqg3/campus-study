package com.campus.study.module.ai.service.impl;

import com.campus.study.common.BizException;
import com.campus.study.module.ai.client.ModelClient;
import com.campus.study.module.ai.dto.AiAskRequest;
import com.campus.study.module.ai.entity.AiChatRecord;
import com.campus.study.module.ai.mapper.AiChatRecordMapper;
import com.campus.study.module.ai.vo.AiAnswerVO;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.mapper.StudyMaterialMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiChatServiceImplTest {

    @Mock
    private AiChatRecordMapper chatRecordMapper;
    @Mock
    private StudyMaterialMapper materialMapper;
    @Mock
    private ModelClient modelClient;

    private AiChatServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AiChatServiceImpl(chatRecordMapper, materialMapper, modelClient);
    }

    private StudyMaterial relatedMaterial() {
        StudyMaterial m = new StudyMaterial();
        m.setMaterialId(3L);
        m.setTitle("操作系统二手学习资料 #3");
        m.setPrice(new BigDecimal("31.48"));
        m.setStatus(1);
        return m;
    }

    private AiAskRequest askRequest(String question) {
        AiAskRequest req = new AiAskRequest();
        req.setCourseId(3L);
        req.setQuestion(question);
        return req;
    }

    @Test
    @DisplayName("未配置 AI Key 时应走演示模式并保存历史记录")
    void askWithoutApiKeyShouldUseDemoAnswerAndSaveRecord() {
        when(modelClient.isConfigured()).thenReturn(false);
        when(materialMapper.selectList(any())).thenReturn(List.of(relatedMaterial()));
        doAnswer(inv -> {
            AiChatRecord record = inv.getArgument(0);
            record.setChatId(100L);
            return 1;
        }).when(chatRecordMapper).insert(any(AiChatRecord.class));

        AiAnswerVO vo = service.ask(1025L, askRequest("死锁的四个必要条件是什么？"));

        assertEquals(100L, vo.getChatId());
        assertTrue(vo.getDemo());
        assertTrue(vo.getAnswer().startsWith("【演示模式】"));
        assertTrue(vo.getAnswer().contains("死锁的四个必要条件是什么？"));
        assertTrue(vo.getAnswer().contains("操作系统二手学习资料 #3"));
        assertEquals(List.of("操作系统二手学习资料 #3（¥31.48）"), vo.getCitedMaterials());
        assertNotNull(vo.getResponseMs());
        assertTrue(vo.getResponseMs() >= 0);
        verify(modelClient, never()).chat(anyString(), anyString(), anyList());

        ArgumentCaptor<AiChatRecord> captor = ArgumentCaptor.forClass(AiChatRecord.class);
        verify(chatRecordMapper).insert(captor.capture());
        AiChatRecord saved = captor.getValue();
        assertEquals(1025L, saved.getUserId());
        assertEquals(3L, saved.getCourseId());
        assertEquals("死锁的四个必要条件是什么？", saved.getQuestion());
        assertEquals(vo.getAnswer(), saved.getAnswer());
        assertEquals("[3]", saved.getCitedMaterials());
        assertEquals(0, saved.getFeedback());
    }

    @Test
    @DisplayName("演示模式下超长问题应截断到 40 字并保留省略号")
    void askWithLongQuestionShouldTruncateInDemoAnswer() {
        when(modelClient.isConfigured()).thenReturn(false);
        when(materialMapper.selectList(any())).thenReturn(List.of());
        when(chatRecordMapper.insert(any(AiChatRecord.class))).thenReturn(1);
        String longQuestion = "1234567890".repeat(6);

        AiAnswerVO vo = service.ask(1025L, askRequest(longQuestion));

        assertTrue(vo.getAnswer().contains(longQuestion.substring(0, 40) + "…"));
        assertFalse(vo.getAnswer().contains(longQuestion));
        assertTrue(vo.getAnswer().contains("【演示模式】"));
    }

    @Test
    @DisplayName("配置 AI Key 时应调用大模型并返回真实回答")
    void askWithApiKeyShouldCallModelClient() {
        when(modelClient.isConfigured()).thenReturn(true);
        when(materialMapper.selectList(any())).thenReturn(List.of(relatedMaterial()));
        when(modelClient.chat(anyString(), eq("进程和线程的区别？"),
                eq(List.of("操作系统二手学习资料 #3（¥31.48）")))).thenReturn("真实大模型回答");
        when(chatRecordMapper.insert(any(AiChatRecord.class))).thenReturn(1);

        AiAnswerVO vo = service.ask(1025L, askRequest("进程和线程的区别？"));

        assertEquals("真实大模型回答", vo.getAnswer());
        assertFalse(vo.getDemo());
        verify(modelClient).chat(anyString(), eq("进程和线程的区别？"),
                eq(List.of("操作系统二手学习资料 #3（¥31.48）")));
    }

    @Test
    @DisplayName("大模型鉴权失败等业务异常应原样抛出，不写入历史记录")
    void askShouldRethrowBizExceptionFromModelClient() {
        when(modelClient.isConfigured()).thenReturn(true);
        when(materialMapper.selectList(any())).thenReturn(List.of());
        when(modelClient.chat(anyString(), anyString(), anyList()))
                .thenThrow(new BizException(5001, "AI 服务鉴权失败，请检查 AI_API_KEY 配置"));

        BizException ex = assertThrows(BizException.class,
                () -> service.ask(1025L, askRequest("栈和队列的区别？")));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务鉴权失败，请检查 AI_API_KEY 配置", ex.getMessage());
        verify(chatRecordMapper, never()).insert(any(AiChatRecord.class));
    }

    @Test
    @DisplayName("大模型抛出未知运行时异常应统一转换为 AI 服务暂不可用")
    void askShouldWrapUnknownRuntimeException() {
        when(modelClient.isConfigured()).thenReturn(true);
        when(materialMapper.selectList(any())).thenReturn(List.of());
        when(modelClient.chat(anyString(), anyString(), anyList()))
                .thenThrow(new IllegalStateException("boom"));

        BizException ex = assertThrows(BizException.class,
                () -> service.ask(1025L, askRequest("栈和队列的区别？")));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务暂不可用，请稍后重试", ex.getMessage());
        verify(chatRecordMapper, never()).insert(any(AiChatRecord.class));
    }

    @Test
    @DisplayName("本人评价自己的问答记录应成功更新")
    void updateFeedbackShouldSucceedForOwner() {
        AiChatRecord record = new AiChatRecord();
        record.setChatId(100L);
        record.setUserId(1025L);
        record.setFeedback(0);
        when(chatRecordMapper.selectById(100L)).thenReturn(record);
        when(chatRecordMapper.updateById(record)).thenReturn(1);

        boolean ok = service.updateFeedback(1025L, 100L, 1);

        assertTrue(ok);
        assertEquals(1, record.getFeedback());
        verify(chatRecordMapper).updateById(record);
    }

    @Test
    @DisplayName("评价他人问答记录应返回 false 且不更新")
    void updateFeedbackShouldRejectOtherUsersRecord() {
        AiChatRecord record = new AiChatRecord();
        record.setChatId(100L);
        record.setUserId(9999L);
        when(chatRecordMapper.selectById(100L)).thenReturn(record);

        assertFalse(service.updateFeedback(1025L, 100L, 1));
        verify(chatRecordMapper, never()).updateById(any(AiChatRecord.class));
    }

    @Test
    @DisplayName("评价不存在的记录应返回 false")
    void updateFeedbackShouldReturnFalseWhenRecordMissing() {
        when(chatRecordMapper.selectById(200L)).thenReturn(null);

        assertFalse(service.updateFeedback(1025L, 200L, 2));
        verify(chatRecordMapper, never()).updateById(any(AiChatRecord.class));
    }
}
