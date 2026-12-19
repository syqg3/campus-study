package com.campus.study.module.order.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.campus.study.common.BizException;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.mapper.StudyMaterialMapper;
import com.campus.study.module.material.service.StudyMaterialService;
import com.campus.study.module.order.dto.OrderCreateRequest;
import com.campus.study.module.order.entity.TradeOrder;
import com.campus.study.module.order.mapper.TradeOrderMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TradeOrderServiceImplTest {

    @Mock
    private StudyMaterialMapper materialMapper;
    @Mock
    private StudyMaterialService materialService;
    @Mock
    private TradeOrderMapper orderMapper;

    private TradeOrderServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        // 纯单元测试不启动 Spring/MyBatis 容器，需手动初始化实体元数据供 LambdaUpdateWrapper 解析列名
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, StudyMaterial.class);
        TableInfoHelper.initTableInfo(assistant, TradeOrder.class);
    }

    @BeforeEach
    void setUp() {
        service = new TradeOrderServiceImpl(materialMapper, materialService);
        ReflectionTestUtils.setField(service, "baseMapper", orderMapper);
    }

    private StudyMaterial material(long id, long sellerId, int status) {
        StudyMaterial m = new StudyMaterial();
        m.setMaterialId(id);
        m.setSellerId(sellerId);
        m.setTitle("测试资料 #" + id);
        m.setPrice(new BigDecimal("12.50"));
        m.setStatus(status);
        return m;
    }

    private TradeOrder order(long id, long buyerId, long sellerId, int status, long materialId) {
        TradeOrder o = new TradeOrder();
        o.setOrderId(id);
        o.setOrderNo("CS202612191200001234");
        o.setMaterialId(materialId);
        o.setBuyerId(buyerId);
        o.setSellerId(sellerId);
        o.setAmount(new BigDecimal("12.50"));
        o.setTradeType(1);
        o.setStatus(status);
        return o;
    }

    private OrderCreateRequest createRequest(long materialId, int tradeType) {
        OrderCreateRequest req = new OrderCreateRequest();
        req.setMaterialId(materialId);
        req.setTradeType(tradeType);
        return req;
    }

    private void stubMaterialLock(int affectedRows) {
        when(materialMapper.update(ArgumentMatchers.<StudyMaterial>isNull(),
                ArgumentMatchers.<Wrapper<StudyMaterial>>any())).thenReturn(affectedRows);
    }

    @Test
    @DisplayName("线下面交下单：锁定资料（1->2）、创建待确认订单并清理详情缓存")
    void createOfflineOrderShouldLockMaterialAndEvictCache() {
        StudyMaterial m = material(5L, 99L, 1);
        when(materialMapper.selectById(5L)).thenReturn(m);
        stubMaterialLock(1);
        doAnswer(inv -> {
            TradeOrder saved = inv.getArgument(0);
            saved.setOrderId(32769L);
            return 1;
        }).when(orderMapper).insert(any(TradeOrder.class));

        long before = System.currentTimeMillis();
        Long orderId = service.create(10L, createRequest(5L, 1));

        assertEquals(32769L, orderId);
        ArgumentCaptor<TradeOrder> captor = ArgumentCaptor.forClass(TradeOrder.class);
        verify(orderMapper).insert(captor.capture());
        TradeOrder saved = captor.getValue();
        assertTrue(saved.getOrderNo().startsWith("CS"));
        assertEquals(20, saved.getOrderNo().length());
        assertEquals(5L, saved.getMaterialId());
        assertEquals(10L, saved.getBuyerId());
        assertEquals(99L, saved.getSellerId());
        assertEquals(new BigDecimal("12.50"), saved.getAmount());
        assertEquals(1, saved.getTradeType());
        assertEquals(0, saved.getStatus());
        assertTrue(saved.getExpireTime().isAfter(LocalDateTime.now().plusHours(23)));
        assertTrue(saved.getExpireTime().isBefore(LocalDateTime.now().plusHours(25)));
        verify(materialService).evictDetailCache(5L);
        assertTrue(System.currentTimeMillis() >= before);
    }

    @Test
    @DisplayName("线上支付下单：订单状态为待支付（1），30 分钟内有效")
    void createOnlineOrderShouldSetPendingPayStatus() {
        when(materialMapper.selectById(5L)).thenReturn(material(5L, 99L, 1));
        stubMaterialLock(1);
        doAnswer(inv -> {
            TradeOrder saved = inv.getArgument(0);
            saved.setOrderId(32770L);
            return 1;
        }).when(orderMapper).insert(any(TradeOrder.class));

        service.create(10L, createRequest(5L, 2));

        ArgumentCaptor<TradeOrder> captor = ArgumentCaptor.forClass(TradeOrder.class);
        verify(orderMapper).insert(captor.capture());
        TradeOrder saved = captor.getValue();
        assertEquals(1, saved.getStatus());
        assertEquals(2, saved.getTradeType());
        assertTrue(saved.getExpireTime().isAfter(LocalDateTime.now().plusMinutes(29)));
        assertTrue(saved.getExpireTime().isBefore(LocalDateTime.now().plusMinutes(31)));
        verify(materialService).evictDetailCache(5L);
    }

    @Test
    @DisplayName("购买自己发布的资料应返回 400")
    void createOrderForOwnMaterialShouldFail() {
        when(materialMapper.selectById(5L)).thenReturn(material(5L, 10L, 1));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(10L, createRequest(5L, 1)));

        assertEquals(400, ex.getCode());
        assertEquals("不能购买自己发布的资料", ex.getMessage());
        verify(materialMapper, never()).update(any(), any());
        verify(orderMapper, never()).insert(any(TradeOrder.class));
    }

    @Test
    @DisplayName("下单不存在的资料或非在售资料应返回 4001")
    void createOrderForUnavailableMaterialShouldFail() {
        when(materialMapper.selectById(5L)).thenReturn(material(5L, 99L, 2));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(10L, createRequest(5L, 1)));

        assertEquals(4001, ex.getCode());
        assertEquals("资料不存在或已下架", ex.getMessage());
        verify(orderMapper, never()).insert(any(TradeOrder.class));
    }

    @Test
    @DisplayName("并发下资料已被其他同学锁定应返回 4002")
    void createOrderWhenMaterialAlreadyLockedShouldFail() {
        when(materialMapper.selectById(5L)).thenReturn(material(5L, 99L, 1));
        stubMaterialLock(0);

        BizException ex = assertThrows(BizException.class,
                () -> service.create(10L, createRequest(5L, 1)));

        assertEquals(4002, ex.getCode());
        assertEquals("资料已被其他同学锁定，请刷新后重试", ex.getMessage());
        verify(orderMapper, never()).insert(any(TradeOrder.class));
        verify(materialService, never()).evictDetailCache(any());
    }

    @Test
    @DisplayName("订单不存在时取消应失败")
    void cancelMissingOrderShouldFail() {
        when(orderMapper.selectById(32769L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.cancel(10L, 32769L));
        assertEquals("订单不存在", ex.getMessage());
    }

    @Test
    @DisplayName("非买卖双方取消订单应返回 403")
    void cancelByUnrelatedUserShouldFail() {
        when(orderMapper.selectById(32769L)).thenReturn(order(32769L, 10L, 20L, 0, 5L));

        BizException ex = assertThrows(BizException.class, () -> service.cancel(30L, 32769L));
        assertEquals(403, ex.getCode());
        assertEquals("无权操作该订单", ex.getMessage());
        verify(orderMapper, never()).updateById(any(TradeOrder.class));
    }

    @Test
    @DisplayName("已完成订单不可取消")
    void cancelFinishedOrderShouldFail() {
        when(orderMapper.selectById(32769L)).thenReturn(order(32769L, 10L, 20L, 3, 5L));

        BizException ex = assertThrows(BizException.class, () -> service.cancel(10L, 32769L));
        assertEquals(400, ex.getCode());
        assertEquals("当前订单状态不可取消", ex.getMessage());
    }

    @Test
    @DisplayName("取消待确认订单：状态改为 4，释放资料并清理详情缓存")
    void cancelShouldUpdateStatusReleaseMaterialAndEvictCache() {
        TradeOrder o = order(32769L, 10L, 20L, 0, 5L);
        when(orderMapper.selectById(32769L)).thenReturn(o);
        when(orderMapper.updateById(any(TradeOrder.class))).thenReturn(1);
        stubMaterialLock(1);

        service.cancel(10L, 32769L);

        assertEquals(4, o.getStatus());
        verify(orderMapper).updateById(o);
        verify(materialMapper).update(isNull(), any());
        verify(materialService).evictDetailCache(5L);
    }

    @Test
    @DisplayName("确认收货人不是买家时应失败")
    void confirmByNonBuyerShouldFail() {
        when(orderMapper.selectById(32769L)).thenReturn(order(32769L, 10L, 20L, 2, 5L));

        BizException ex = assertThrows(BizException.class, () -> service.confirm(30L, 32769L));
        assertEquals("订单不存在", ex.getMessage());
    }

    @Test
    @DisplayName("未支付订单不可确认收货")
    void confirmUnpaidOrderShouldFail() {
        when(orderMapper.selectById(32769L)).thenReturn(order(32769L, 10L, 20L, 1, 5L));

        BizException ex = assertThrows(BizException.class, () -> service.confirm(10L, 32769L));
        assertEquals(400, ex.getCode());
        assertEquals("订单尚未支付或已面交，暂不可确认收货", ex.getMessage());
    }

    @Test
    @DisplayName("待面交订单确认收货：状态改为 3，资料标记已售出并清理缓存")
    void confirmShouldFinishOrderAndMarkMaterialSold() {
        TradeOrder o = order(32769L, 10L, 20L, 2, 5L);
        when(orderMapper.selectById(32769L)).thenReturn(o);
        when(orderMapper.updateById(any(TradeOrder.class))).thenReturn(1);
        stubMaterialLock(1);

        service.confirm(10L, 32769L);

        assertEquals(3, o.getStatus());
        assertNotNull(o.getFinishTime());
        verify(orderMapper).updateById(o);
        verify(materialMapper).update(isNull(), any());
        verify(materialService).evictDetailCache(5L);
    }

    @Test
    @DisplayName("超时订单批量关闭：状态改为 5，并逐笔释放资料与缓存")
    void closeExpiredShouldCloseAllExpiredOrdersAndEvictCache() {
        TradeOrder o1 = order(1001L, 10L, 20L, 0, 5L);
        TradeOrder o2 = order(1002L, 11L, 21L, 1, 6L);
        when(orderMapper.selectList(any())).thenReturn(List.of(o1, o2));
        when(orderMapper.updateById(any(TradeOrder.class))).thenReturn(1);
        stubMaterialLock(1);

        int count = service.closeExpired();

        assertEquals(2, count);
        assertEquals(5, o1.getStatus());
        assertEquals(5, o2.getStatus());
        verify(orderMapper, times(2)).updateById(any(TradeOrder.class));
        verify(materialService).evictDetailCache(5L);
        verify(materialService).evictDetailCache(6L);
        verify(materialMapper, times(2)).update(isNull(), any());
        verify(materialMapper, never()).selectById(eq(5L));
    }
}
