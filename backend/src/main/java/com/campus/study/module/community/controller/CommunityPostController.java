package com.campus.study.module.community.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.study.common.Result;
import com.campus.study.interceptor.JwtInterceptor;
import com.campus.study.module.community.dto.CommunityPostRequest;
import com.campus.study.module.community.entity.CommunityPost;
import com.campus.study.module.community.service.CommunityPostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/community/posts")
@RequiredArgsConstructor
public class CommunityPostController {

    private final CommunityPostService postService;

    @GetMapping
    public Result<IPage<CommunityPost>> page(@RequestParam(required = false) Long courseId,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return Result.success(postService.pagePosts(courseId, page, size));
    }

    @PostMapping
    public Result<Long> publish(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                @Valid @RequestBody CommunityPostRequest request) {
        return Result.success(postService.publish(userId, request));
    }
}
