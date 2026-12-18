package com.campus.study.module.ai.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AiAnswerVO {
    private Long chatId;
    private String answer;
    private Integer responseMs;
    private List<String> citedMaterials;
    /** 是否为未配置大模型 Key 时的本地演示回答 */
    private Boolean demo;
}
