package com.campus.study.module.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.study.common.BizException;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.mapper.StudyMaterialMapper;
import com.campus.study.module.material.service.StudyMaterialService;
import com.campus.study.module.order.dto.OrderCreateRequest;
import com.campus.study.module.order.entity.TradeOrder;
import com.campus.study.module.order.mapper.TradeOrderMapper;
import com.campus.study.module.order.service.TradeOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class TradeOrderServiceImpl extends ServiceImpl<TradeOrderMapper, TradeOrder>
        implements TradeOrderService {

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final StudyMaterialMapper materialMapper;
    private final StudyMaterialService materialService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long buyerId, OrderCreateRequest request) {
        StudyMaterial material = materialMapper.selectById(request.getMaterialId());
        if (material == null || material.getStatus() != 1) {
            throw new BizException(4001, "资料不存在或已下架");
        }
        if (material.getSellerId().equals(buyerId)) {
            throw new BizException(400, "不能购买自己发布的资料");
        }
        // 条件更新锁定资料（状态 1 在售 -> 2 已锁定），避免并发重复下单
        int locked = materialMapper.update(null, new LambdaUpdateWrapper<StudyMaterial>()
                .eq(StudyMaterial::getMaterialId, material.getMaterialId())
                .eq(StudyMaterial::getStatus, 1)
                .set(StudyMaterial::getStatus, 2));
        if (locked == 0) {
            throw new BizException(4002, "资料已被其他同学锁定，请刷新后重试");
        }
        TradeOrder order = new TradeOrder();
        order.setOrderNo("CS" + LocalDateTime.now().format(ORDER_NO_FMT)
                + ThreadLocalRandom.current().nextInt(1000, 10000));
        order.setMaterialId(material.getMaterialId());
        order.setBuyerId(buyerId);
        order.setSellerId(material.getSellerId());
        order.setAmount(material.getPrice());
        order.setTradeType(request.getTradeType());
        // 线上支付需在 30 分钟内付款，线下面交由卖家在 24 小时内确认
        if (request.getTradeType() == 2) {
            order.setStatus(1);
            order.setExpireTime(LocalDateTime.now().plusMinutes(30));
        } else {
            order.setStatus(0);
            order.setExpireTime(LocalDateTime.now().plusHours(24));
        }
        this.save(order);
        materialService.evictDetailCache(material.getMaterialId());
        return order.getOrderId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, Long orderId) {
        TradeOrder order = this.getById(orderId);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new BizException(400, "当前订单状态不可取消");
        }
        order.setStatus(4);
        this.updateById(order);
        releaseMaterial(order.getMaterialId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long buyerId, Long orderId) {
        TradeOrder order = this.getById(orderId);
        if (order == null || !order.getBuyerId().equals(buyerId)) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != 2) {
            throw new BizException(400, "订单尚未支付或已面交，暂不可确认收货");
        }
        order.setStatus(3);
        order.setFinishTime(LocalDateTime.now());
        this.updateById(order);
        materialMapper.update(null, new LambdaUpdateWrapper<StudyMaterial>()
                .eq(StudyMaterial::getMaterialId, order.getMaterialId())
                .set(StudyMaterial::getStatus, 3));
        materialService.evictDetailCache(order.getMaterialId());
    }

    @Override
    public IPage<TradeOrder> pageByBuyer(Long buyerId, long page, long size) {
        return this.page(new Page<>(page, size), new LambdaQueryWrapper<TradeOrder>()
                .eq(TradeOrder::getBuyerId, buyerId)
                .orderByDesc(TradeOrder::getCreatedAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int closeExpired() {
        List<TradeOrder> expired = this.list(new LambdaQueryWrapper<TradeOrder>()
                .in(TradeOrder::getStatus, 0, 1)
                .lt(TradeOrder::getExpireTime, LocalDateTime.now()));
        for (TradeOrder order : expired) {
            order.setStatus(5);
            this.updateById(order);
            releaseMaterial(order.getMaterialId());
        }
        return expired.size();
    }

    private void releaseMaterial(Long materialId) {
        materialMapper.update(null, new LambdaUpdateWrapper<StudyMaterial>()
                .eq(StudyMaterial::getMaterialId, materialId)
                .eq(StudyMaterial::getStatus, 2)
                .set(StudyMaterial::getStatus, 1));
        materialService.evictDetailCache(materialId);
    }
}
