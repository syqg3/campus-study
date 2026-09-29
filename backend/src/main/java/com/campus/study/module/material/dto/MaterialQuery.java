package com.campus.study.module.material.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 二手资料列表查询条件
 */
@Data
public class MaterialQuery {

    private Long courseId;
    private Integer category;
    private Integer conditionLevel;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String keyword;
}
