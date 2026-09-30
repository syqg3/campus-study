package com.campus.study.module.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 问答记录
 */
@Data
@TableName("ai_chat_record")
public class AiChatRecord {

    @TableId(type = IdType.AUTO)
    private Long chatId;
    private Long userId;
    private Long courseId;
    private String question;
    private String answer;
    /** 推荐资料的 ID 数组，JSON 字符串，如 [12,18,35] */
    private String citedMaterials;
    /** 首字响应耗时（毫秒） */
    private Integer responseMs;
    /** 0 未评价 1 有用 2 没用 */
    private Integer feedback;
    private LocalDateTime createdAt;
}
