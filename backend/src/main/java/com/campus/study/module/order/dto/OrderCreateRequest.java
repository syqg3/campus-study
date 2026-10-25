package com.campus.study.module.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderCreateRequest {

    @NotNull(message = "请选择要购买的资料")
    private Long materialId;

    /** 1 线下面交 2 线上支付 */
    @NotNull(message = "请选择交易方式")
    private Integer tradeType;
}
