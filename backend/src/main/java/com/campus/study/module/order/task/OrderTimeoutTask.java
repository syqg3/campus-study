package com.campus.study.module.order.task;

import com.campus.study.module.order.service.TradeOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每 5 分钟关闭一次超时未支付 / 未确认的订单，并释放被锁定的资料
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final TradeOrderService orderService;

    @Scheduled(cron = "0 */5 * * * ?")
    public void closeExpiredOrders() {
        int count = orderService.closeExpired();
        if (count > 0) {
            log.info("关闭超时订单 {} 笔", count);
        }
    }
}
