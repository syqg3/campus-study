package com.campus.study.module.material.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.study.common.Result;
import com.campus.study.interceptor.JwtInterceptor;
import com.campus.study.module.material.dto.MaterialPublishRequest;
import com.campus.study.module.material.dto.MaterialQuery;
import com.campus.study.module.material.entity.StudyMaterial;
import com.campus.study.module.material.service.StudyMaterialService;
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
@RequestMapping("/api/materials")
@RequiredArgsConstructor
public class StudyMaterialController {

    private final StudyMaterialService materialService;

    @GetMapping
    public Result<IPage<StudyMaterial>> page(MaterialQuery query,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "12") int size) {
        return Result.success(materialService.pageOnSale(query, page, size));
    }

    @GetMapping("/{materialId}")
    public Result<StudyMaterial> detail(@PathVariable Long materialId) {
        StudyMaterial material = materialService.getDetail(materialId);
        if (material == null) {
            return Result.fail(4001, "资料不存在或已下架");
        }
        return Result.success(material);
    }

    @PostMapping
    public Result<Long> publish(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                @Valid @RequestBody MaterialPublishRequest request) {
        return Result.success(materialService.publish(userId, request));
    }

    @PutMapping("/{materialId}/audit")
    public Result<Void> audit(@PathVariable Long materialId, @RequestParam boolean pass,
                              @RequestParam(required = false) String remark,
                              @RequestAttribute(JwtInterceptor.ATTR_ROLE) Integer role) {
        materialService.audit(materialId, pass, remark, role);
        return Result.success();
    }

    @PutMapping("/{materialId}/status")
    public Result<Void> updateStatus(@PathVariable Long materialId, @RequestParam Integer status,
                                     @RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId) {
        materialService.updateStatus(materialId, status, userId);
        return Result.success();
    }
}
