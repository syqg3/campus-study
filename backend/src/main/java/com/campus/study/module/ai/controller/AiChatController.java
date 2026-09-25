package com.campus.study.module.ai.controller;

import com.campus.study.common.Result;
import com.campus.study.interceptor.JwtInterceptor;
import com.campus.study.module.ai.dto.AiAskRequest;
import com.campus.study.module.ai.entity.AiChatRecord;
import com.campus.study.module.ai.service.AiChatService;
import com.campus.study.module.ai.vo.AiAnswerVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;

    @PostMapping("/ask")
    public Result<AiAnswerVO> ask(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                  @Valid @RequestBody AiAskRequest request) {
        return Result.success(aiChatService.ask(userId, request));
    }

    @GetMapping("/history")
    public Result<List<AiChatRecord>> history(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                              @RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size) {
        return Result.success(aiChatService.pageHistory(userId, page, size).getRecords());
    }

    @PostMapping("/{chatId}/feedback")
    public Result<Void> feedback(@RequestAttribute(JwtInterceptor.ATTR_USER_ID) Long userId,
                                 @PathVariable Long chatId,
                                 @RequestParam Integer feedback) {
        if (!aiChatService.updateFeedback(userId, chatId, feedback)) {
            return Result.fail(4004, "问答记录不存在");
        }
        return Result.success();
    }
}
