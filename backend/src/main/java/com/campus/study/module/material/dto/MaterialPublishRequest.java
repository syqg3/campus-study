package com.campus.study.module.material.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MaterialPublishRequest {

    @NotNull(message = "请选择所属课程")
    private Long courseId;

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过 100 字")
    private String title;

    @NotNull(message = "请选择资料品类")
    private Integer category;

    @NotNull(message = "请填写售价")
    @DecimalMin(value = "0.01", message = "售价必须大于 0")
    private BigDecimal price;

    private BigDecimal originalPrice;

    @NotNull(message = "请选择成色")
    private Integer conditionLevel;

    @Size(max = 2000, message = "描述不能超过 2000 字")
    private String description;

    private String coverUrl;
    /** 图片 URL 数组的 JSON 字符串 */
    private String images;
}
