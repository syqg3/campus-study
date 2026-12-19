package com.campus.study.module.material.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.study.common.BizException;
import com.campus.study.module.material.dto.MaterialPublishRequest;
import com.campus.study.module.material.dto.MaterialQuery;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.mapper.StudyMaterialMapper;
import com.campus.study.module.material.service.StudyMaterialService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class StudyMaterialServiceImpl extends ServiceImpl<StudyMaterialMapper, StudyMaterial>
        implements StudyMaterialService {

    private static final String KEY_PREFIX = "material:detail:";
    /** 管理员角色编号 */
    private static final int ROLE_ADMIN = 1;
    /** 缓存空值占位，防止缓存穿透 */
    private static final String NULL_PLACEHOLDER = "__NULL__";
    private static final Duration TTL = Duration.ofMinutes(30);

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public IPage<StudyMaterial> pageOnSale(MaterialQuery query, int page, int size) {
        LambdaQueryWrapper<StudyMaterial> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudyMaterial::getStatus, 1)
                .eq(query.getCourseId() != null, StudyMaterial::getCourseId, query.getCourseId())
                .eq(query.getCategory() != null, StudyMaterial::getCategory, query.getCategory())
                .eq(query.getConditionLevel() != null, StudyMaterial::getConditionLevel, query.getConditionLevel())
                .ge(query.getMinPrice() != null, StudyMaterial::getPrice, query.getMinPrice())
                .le(query.getMaxPrice() != null, StudyMaterial::getPrice, query.getMaxPrice())
                .like(StringUtils.hasText(query.getKeyword()), StudyMaterial::getTitle, query.getKeyword())
                .orderByDesc(StudyMaterial::getCreatedAt);
        return this.page(new Page<>(page, size), wrapper);
    }

    @Override
    public StudyMaterial getDetail(Long materialId) {
        String key = KEY_PREFIX + materialId;
        Object cache = redisTemplate.opsForValue().get(key);
        if (cache != null) {
            return NULL_PLACEHOLDER.equals(cache) ? null : (StudyMaterial) cache;
        }
        StudyMaterial material = this.getById(materialId);
        if (material == null || material.getStatus() != 1) {
            redisTemplate.opsForValue().set(key, NULL_PLACEHOLDER, Duration.ofSeconds(60));
            return null;
        }
        long ttl = TTL.getSeconds() + ThreadLocalRandom.current().nextInt(300);
        redisTemplate.opsForValue().set(key, material, Duration.ofSeconds(ttl));
        return material;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(Long sellerId, MaterialPublishRequest request) {
        StudyMaterial material = new StudyMaterial();
        material.setSellerId(sellerId);
        material.setCourseId(request.getCourseId());
        material.setTitle(request.getTitle());
        material.setCategory(request.getCategory());
        material.setPrice(request.getPrice());
        material.setOriginalPrice(request.getOriginalPrice());
        material.setConditionLevel(request.getConditionLevel());
        material.setDescription(request.getDescription());
        material.setCoverUrl(request.getCoverUrl());
        material.setImages(request.getImages());
        material.setStatus(0);
        material.setViewCount(0);
        this.save(material);
        return material.getMaterialId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long materialId, boolean pass, String remark, Integer operatorRole) {
        if (operatorRole == null || operatorRole != ROLE_ADMIN) {
            throw new BizException(403, "无权限审核资料");
        }
        StudyMaterial material = this.getById(materialId);
        if (material == null) {
            throw new BizException("资料不存在");
        }
        if (material.getStatus() != 0) {
            throw new BizException("该资料不处于待审核状态");
        }
        material.setStatus(pass ? 1 : 5);
        material.setAuditRemark(pass ? null : remark);
        this.updateById(material);
        evictDetailCache(materialId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long materialId, Integer status, Long operatorId) {
        StudyMaterial material = this.getById(materialId);
        if (material == null) {
            throw new BizException("资料不存在");
        }
        if (!material.getSellerId().equals(operatorId)) {
            throw new BizException(403, "无权操作该资料");
        }
        // 卖家只能下架（4）或标记已售出（3），不能通过状态接口把待审核资料直接改为在售
        if (status == null || (status != 3 && status != 4)) {
            throw new BizException(400, "卖家仅可将资料标记为已售出或下架");
        }
        material.setStatus(status);
        this.updateById(material);
        evictDetailCache(materialId);
    }

    @Override
    public void evictDetailCache(Long materialId) {
        if (materialId != null) {
            redisTemplate.delete(KEY_PREFIX + materialId);
        }
    }
}
