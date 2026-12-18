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

        boolean demo = !modelClient.isConfigured();
        String answer;
        try {
            answer = demo
                    ? buildDemoAnswer(request.getQuestion(), related)
                    : modelClient.chat(SYSTEM_PROMPT, request.getQuestion(), context);
        } catch (BizException e) {
            // 保留大模型客户端给出的准确错误提示（鉴权失败、频率限制、超时、连接失败等）
            throw e;
        } catch (RuntimeException e) {
            throw new BizException(5001, "AI 服务暂不可用，请稍后重试");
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

        return new AiAnswerVO(record.getChatId(), answer, responseMs, context, demo);
    }

    /**
     * 未配置 AI_API_KEY 时的本地演示回答，保证不联网也能完整演示答疑流程
     */
    private String buildDemoAnswer(String question, List<StudyMaterial> related) {
        String q = question == null ? "" : question.trim();
        if (q.length() > 40) {
            q = q.substring(0, 40) + "…";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("【演示模式】当前未配置 AI_API_KEY，以下为本地生成的示例回答。\n\n");
        sb.append("关于「").append(q).append("」：\n");
        sb.append("1. 概念要点：先明确题目涉及的核心概念、成立条件与适用范围，再对照教材定义逐条核对。\n");
        sb.append("2. 分析思路：把问题拆成“已知条件 → 判定依据 → 结论”三步，先判断满足哪条判定条件，再给出结论和理由。\n");
        sb.append("3. 小例题：从最简单的情形入手，写出已知条件，按上面的判定步骤完整推导一遍。\n");
        sb.append("4. 易错提醒：注意区分相近概念的定义与前提（如充分条件与必要条件），答题时写清依据。\n");
        if (related != null && !related.isEmpty()) {
            sb.append("5. 相关在售资料：")
                    .append(related.stream().map(StudyMaterial::getTitle).collect(Collectors.joining("、")))
                    .append("，可按需到「二手资料」查看。\n");
        }
        sb.append("配置环境变量 AI_API_KEY 并重启后端后，将自动切换为真实大模型回答。");
        return sb.toString();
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
