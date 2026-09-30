package com.campus.study.module.material.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 二手学习资料
 */
@Data
@TableName("study_material")
public class StudyMaterial {

    @TableId(type = IdType.AUTO)
    private Long materialId;
    private Long sellerId;
    private Long courseId;
    private String title;
    /** 1 教材 2 笔记 3 考研真题 4 复习 PPT 5 电子题库 */
    private Integer category;
    private BigDecimal price;
    private BigDecimal originalPrice;
    /** 1 七成新及以下 2 八成新 3 九成新 4 全新 */
    private Integer conditionLevel;
    private String description;
    private String coverUrl;
    private String images;
    /** 0 待审核 1 在售 2 已锁定 3 已售出 4 已下架 5 驳回 */
    private Integer status;
    private String auditRemark;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
