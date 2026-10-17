package com.campus.study.module.order.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.study.common.Result;
import com.campus.study.interceptor.JwtInterceptor;
import com.campus.study.module.order.dto.OrderCreateRequest;
import com.campus.study.module.order.entity.TradeOrder;
import com.campus.study.module.order.service.TradeOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class TradeOrderController {

    private final TradeOrderService orderService;

    @PostMapping
    public Result<Long> create(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                               @Valid @RequestBody OrderCreateRequest request) {
        return Result.success(orderService.create(userId, request));
    }

    @GetMapping
    public Result<IPage<TradeOrder>> myOrders(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                              @RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size) {
        return Result.success(orderService.pageByBuyer(userId, page, size));
    }

    @PutMapping("/{orderId}/cancel")
    public Result<Void> cancel(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                               @PathVariable Long orderId) {
        orderService.cancel(userId, orderId);
        return Result.success();
    }

    @PutMapping("/{orderId}/confirm")
    public Result<Void> confirm(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                @PathVariable Long orderId) {
        orderService.confirm(userId, orderId);
        return Result.success();
    }
}
