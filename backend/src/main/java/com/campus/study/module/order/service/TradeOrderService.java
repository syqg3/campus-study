package com.campus.study.module.order.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.study.module.order.dto.OrderCreateRequest;
import com.campus.study.module.order.entity.TradeOrder;

public interface TradeOrderService {

    Long create(Long buyerId, OrderCreateRequest request);

    void cancel(Long userId, Long orderId);

    void confirm(Long buyerId, Long orderId);

    IPage<TradeOrder> pageByBuyer(Long buyerId, long page, long size);

    int closeExpired();
}
