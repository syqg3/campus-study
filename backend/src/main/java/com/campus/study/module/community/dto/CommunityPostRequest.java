package com.campus.study.module.community.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CommunityPostRequest {

    private Long courseId;

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过 100 字")
    private String title;

    @NotBlank(message = "正文不能为空")
    @Size(max = 5000, message = "正文不能超过 5000 字")
    private String content;

    private String images;
}
