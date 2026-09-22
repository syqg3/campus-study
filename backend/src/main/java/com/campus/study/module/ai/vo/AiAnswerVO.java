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
}
