package com.campus.study.module.material.service.impl;

import com.campus.study.common.BizException;
import com.campus.study.module.material.dto.MaterialPublishRequest;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.mapper.StudyMaterialMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyMaterialServiceImplTest {

    private static final String KEY = "material:detail:10";

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;
    @Mock
    private StudyMaterialMapper materialMapper;

    private StudyMaterialServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StudyMaterialServiceImpl(redisTemplate);
        ReflectionTestUtils.setField(service, "baseMapper", materialMapper);
    }

    private StudyMaterial material(Long id, Long sellerId, Integer status) {
        StudyMaterial m = new StudyMaterial();
        m.setMaterialId(id);
        m.setSellerId(sellerId);
        m.setTitle("操作系统二手学习资料 #" + id);
        m.setPrice(new BigDecimal("31.48"));
        m.setStatus(status);
        return m;
    }

    @Test
    @DisplayName("普通用户（role=0）调用审核应返回 403，且不查询资料")
    void auditByOrdinaryUserShouldThrow403() {
        BizException ex = assertThrows(BizException.class,
                () -> service.audit(10L, true, null, 0));

        assertEquals(403, ex.getCode());
        assertEquals("无权限审核资料", ex.getMessage());
        verify(materialMapper, never()).selectById(any());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    @DisplayName("角色为空调用审核应返回 403")
    void auditWithNullRoleShouldThrow403() {
        BizException ex = assertThrows(BizException.class,
                () -> service.audit(10L, true, null, null));

        assertEquals(403, ex.getCode());
        verifyNoInteractions(materialMapper, redisTemplate);
    }

    @Test
    @DisplayName("管理员审核通过后状态由 0 变为 1 并清理详情缓存")
    void auditPassByAdminShouldUpdateStatusAndEvictCache() {
        StudyMaterial m = material(10L, 99L, 0);
        when(materialMapper.selectById(10L)).thenReturn(m);
        when(materialMapper.updateById(any(StudyMaterial.class))).thenReturn(1);

        service.audit(10L, true, "ok", 1);

        assertEquals(1, m.getStatus());
        assertNull(m.getAuditRemark());
        verify(materialMapper).updateById(m);
        verify(redisTemplate).delete(KEY);
    }

    @Test
    @DisplayName("管理员驳回后状态变为 5 并记录驳回原因")
    void auditRejectShouldSetRejectStatusAndRemark() {
        StudyMaterial m = material(10L, 99L, 0);
        when(materialMapper.selectById(10L)).thenReturn(m);
        when(materialMapper.updateById(any(StudyMaterial.class))).thenReturn(1);

        service.audit(10L, false, "资料描述不完整", 1);

        assertEquals(5, m.getStatus());
        assertEquals("资料描述不完整", m.getAuditRemark());
        verify(redisTemplate).delete(KEY);
    }

    @Test
    @DisplayName("审核不存在的资料应抛出业务异常")
    void auditMissingMaterialShouldThrowBizException() {
        when(materialMapper.selectById(10L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.audit(10L, true, null, 1));

        assertEquals("资料不存在", ex.getMessage());
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("审核不处于待审核状态的资料应被拒绝")
    void auditNonPendingMaterialShouldThrowBizException() {
        when(materialMapper.selectById(10L)).thenReturn(material(10L, 99L, 1));

        BizException ex = assertThrows(BizException.class,
                () -> service.audit(10L, true, null, 1));

        assertEquals("该资料不处于待审核状态", ex.getMessage());
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("非卖家修改资料状态应返回 403")
    void updateStatusByNonSellerShouldThrow403() {
        when(materialMapper.selectById(10L)).thenReturn(material(10L, 99L, 1));

        BizException ex = assertThrows(BizException.class,
                () -> service.updateStatus(10L, 4, 100L));

        assertEquals(403, ex.getCode());
        assertEquals("无权操作该资料", ex.getMessage());
    }

    @Test
    @DisplayName("卖家不能通过状态接口直接把资料改为在售")
    void updateStatusWithIllegalTargetShouldThrow400() {
        when(materialMapper.selectById(10L)).thenReturn(material(10L, 99L, 0));

        BizException ex = assertThrows(BizException.class,
                () -> service.updateStatus(10L, 1, 99L));

        assertEquals(400, ex.getCode());
        assertEquals("卖家仅可将资料标记为已售出或下架", ex.getMessage());
        verify(materialMapper, never()).updateById(any(StudyMaterial.class));
    }

    @Test
    @DisplayName("卖家标记已售出应更新状态 3 并清理详情缓存")
    void updateStatusSoldOutShouldUpdateAndEvictCache() {
        StudyMaterial m = material(10L, 99L, 1);
        when(materialMapper.selectById(10L)).thenReturn(m);
        when(materialMapper.updateById(any(StudyMaterial.class))).thenReturn(1);

        service.updateStatus(10L, 3, 99L);

        assertEquals(3, m.getStatus());
        verify(redisTemplate).delete(KEY);
    }

    @Test
    @DisplayName("清理缓存时 materialId 为空应安全跳过")
    void evictDetailCacheWithNullIdShouldDoNothing() {
        service.evictDetailCache(null);

        verifyNoInteractions(redisTemplate);
    }

    @Test
    @DisplayName("清理缓存应删除对应详情键")
    void evictDetailCacheShouldDeleteKey() {
        service.evictDetailCache(10L);

        verify(redisTemplate).delete(KEY);
    }

    @Test
    @DisplayName("详情命中缓存应直接返回且不查询数据库")
    void getDetailCacheHitShouldReturnCachedObject() {
        StudyMaterial cached = material(10L, 99L, 1);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn(cached);

        StudyMaterial result = service.getDetail(10L);

        assertSame(cached, result);
        verify(materialMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("缓存空值占位应直接返回 null，防止缓存穿透")
    void getDetailNullPlaceholderShouldReturnNullWithoutDbQuery() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn("__NULL__");

        assertNull(service.getDetail(10L));
        verify(materialMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("详情缓存未命中且资料在售时应回源并写入缓存")
    void getDetailCacheMissShouldLoadFromDbAndCache() {
        StudyMaterial m = material(10L, 99L, 1);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn(null);
        when(materialMapper.selectById(10L)).thenReturn(m);

        StudyMaterial result = service.getDetail(10L);

        assertSame(m, result);
        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(valueOperations).set(eq(KEY), eq(m), ttlCaptor.capture());
        long seconds = ttlCaptor.getValue().getSeconds();
        assertTrue(seconds >= 1800 && seconds < 2100, "TTL 应在 30 分钟基础上加入 0~300 秒随机值");
    }

    @Test
    @DisplayName("资料不存在或已下架时应写入 60 秒空值缓存")
    void getDetailMissingOrOffSaleShouldCacheNullPlaceholder() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn(null);
        when(materialMapper.selectById(10L)).thenReturn(material(10L, 99L, 2));

        assertNull(service.getDetail(10L));
        verify(valueOperations).set(KEY, "__NULL__", Duration.ofSeconds(60));
    }

    @Test
    @DisplayName("发布资料应设置待审核状态、初始浏览量并返回资料编号")
    void publishShouldSetDefaultsAndReturnId() {
        MaterialPublishRequest req = new MaterialPublishRequest();
        req.setCourseId(1L);
        req.setTitle("数据结构期末复习笔记");
        req.setCategory(2);
        req.setConditionLevel(3);
        req.setPrice(new BigDecimal("25.80"));
        req.setOriginalPrice(new BigDecimal("59.00"));
        req.setDescription("含真题解析");
        doAnswer(inv -> {
            StudyMaterial saved = inv.getArgument(0);
            saved.setMaterialId(77L);
            return 1;
        }).when(materialMapper).insert(any(StudyMaterial.class));

        Long id = service.publish(1025L, req);

        assertEquals(77L, id);
        ArgumentCaptor<StudyMaterial> captor = ArgumentCaptor.forClass(StudyMaterial.class);
        verify(materialMapper).insert(captor.capture());
        StudyMaterial saved = captor.getValue();
        assertEquals(1025L, saved.getSellerId());
        assertEquals(1L, saved.getCourseId());
        assertEquals("数据结构期末复习笔记", saved.getTitle());
        assertEquals(2, saved.getCategory());
        assertEquals(3, saved.getConditionLevel());
        assertEquals(new BigDecimal("25.80"), saved.getPrice());
        assertEquals(0, saved.getStatus());
        assertEquals(0, saved.getViewCount());
    }
}
