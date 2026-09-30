package com.campus.study.module.ai.client;

import com.campus.study.common.BizException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 大模型服务调用客户端（OpenAI 兼容接口）
 */
@Slf4j
@Component
public class ModelClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${campus.ai.base-url}")
    private String baseUrl;

    @Value("${campus.ai.api-key}")
    private String apiKey;

    @Value("${campus.ai.model}")
    private String model;

    public String chat(String systemPrompt, String question, List<String> contextMaterials) {
        StringBuilder prompt = new StringBuilder(systemPrompt).append("\n");
        if (contextMaterials != null && !contextMaterials.isEmpty()) {
            prompt.append("可推荐的校内二手资料：")
                    .append(String.join("；", contextMaterials))
                    .append("\n");
        }
        prompt.append("学生问题：").append(question);

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", prompt.toString())),
                "temperature", 0.3,
                "stream", false);
        try {
            Request request = new Request.Builder()
                    .url(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .post(RequestBody.create(objectMapper.writeValueAsString(body), JSON))
                    .build();
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    throw new BizException(5001, "AI 服务暂不可用，请稍后重试");
                }
                JsonNode root = objectMapper.readTree(response.body().string());
                return root.path("choices").path(0).path("message").path("content").asText();
            }
        } catch (IOException e) {
            log.error("调用大模型服务失败", e);
            throw new BizException(5001, "AI 服务暂不可用，请稍后重试");
        }
    }
}
