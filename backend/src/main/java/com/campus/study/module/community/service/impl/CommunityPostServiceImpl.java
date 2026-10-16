package com.campus.study.module.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.study.module.community.dto.CommunityPostRequest;
import com.campus.study.module.community.entity.CommunityPost;
import com.campus.study.module.community.mapper.CommunityPostMapper;
import com.campus.study.module.community.service.CommunityPostService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityPostServiceImpl extends ServiceImpl<CommunityPostMapper, CommunityPost>
        implements CommunityPostService {

    @Override
    public IPage<CommunityPost> pagePosts(Long courseId, int page, int size) {
        return this.page(new Page<>(page, size), new LambdaQueryWrapper<CommunityPost>()
                .eq(CommunityPost::getStatus, 0)
                .eq(courseId != null, CommunityPost::getCourseId, courseId)
                .orderByDesc(CommunityPost::getCreatedAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(Long userId, CommunityPostRequest request) {
        CommunityPost post = new CommunityPost();
        post.setUserId(userId);
        post.setCourseId(request.getCourseId());
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setImages(request.getImages());
        post.setLikeCount(0);
        post.setReplyCount(0);
        post.setStatus(0);
        this.save(post);
        return post.getPostId();
    }
}
