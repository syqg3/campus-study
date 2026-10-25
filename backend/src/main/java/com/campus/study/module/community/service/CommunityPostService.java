package com.campus.study.module.community.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.study.module.community.dto.CommunityPostRequest;
import com.campus.study.module.community.entity.CommunityPost;

public interface CommunityPostService {

    IPage<CommunityPost> pagePosts(Long courseId, int page, int size);

    Long publish(Long userId, CommunityPostRequest request);
}
