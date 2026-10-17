package com.campus.study.module.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 二手资料交易订单
 */
@Data
@TableName("trade_order")
public class TradeOrder {

    @TableId(type = IdType.AUTO)
    private Long orderId;
    private String orderNo;
    private Long materialId;
    private Long buyerId;
    private Long sellerId;
    /** 成交金额快照 */
    private BigDecimal amount;
    /** 1 线下面交 2 线上支付 */
    private Integer tradeType;
    /** 0 待确认 1 待支付 2 待面交/已支付 3 已完成 4 已取消 5 超时关闭 */
    private Integer status;
    private LocalDateTime payTime;
    private LocalDateTime finishTime;
    private LocalDateTime expireTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
