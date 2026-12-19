package com.campus.study.module.material.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.study.module.material.dto.MaterialPublishRequest;
import com.campus.study.module.material.dto.MaterialQuery;
import com.campus.study.module.material.entity.StudyMaterial;

public interface StudyMaterialService extends IService<StudyMaterial> {

    IPage<StudyMaterial> pageOnSale(MaterialQuery query, int page, int size);

    StudyMaterial getDetail(Long materialId);

    Long publish(Long sellerId, MaterialPublishRequest request);

    void audit(Long materialId, boolean pass, String remark, Integer operatorRole);

    void updateStatus(Long materialId, Integer status, Long operatorId);

    /**
     * 清理资料详情缓存，供订单状态变更等跨模块写操作调用
     *
     * @param materialId 资料编号
     */
    void evictDetailCache(Long materialId);
}
