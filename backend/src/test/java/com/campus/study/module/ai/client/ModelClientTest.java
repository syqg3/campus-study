package com.campus.study.module.ai.client;

import com.campus.study.common.BizException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelClientTest {

    private HttpServer server;
    private ModelClient client;
    private final AtomicInteger nextStatus = new AtomicInteger(200);
    private final AtomicReference<String> nextBody = new AtomicReference<>("{}");
    private final AtomicReference<String> capturedAuth = new AtomicReference<>();
    private final AtomicReference<String> capturedPath = new AtomicReference<>();
    private final AtomicReference<String> capturedBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", this::handle);
        server.start();
        int port = server.getAddress().getPort();

        client = new ModelClient();
        ReflectionTestUtils.setField(client, "baseUrl", "http://127.0.0.1:" + port + "/v1");
        ReflectionTestUtils.setField(client, "apiKey", "sk-test");
        ReflectionTestUtils.setField(client, "model", "deepseek-chat");
    }

    private void handle(HttpExchange exchange) throws IOException {
        capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
        capturedPath.set(exchange.getRequestURI().getPath());
        capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        byte[] bytes = nextBody.get().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(nextStatus.get(), bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("apiKey 为空或空白时 isConfigured 返回 false")
    void isConfiguredShouldReflectApiKey() {
        assertTrue(client.isConfigured());

        ReflectionTestUtils.setField(client, "apiKey", "   ");
        assertFalse(client.isConfigured());
        ReflectionTestUtils.setField(client, "apiKey", null);
        assertFalse(client.isConfigured());
    }

    @Test
    @DisplayName("正常响应：应携带 Bearer 密钥并把系统提示、推荐资料与问题拼入请求体")
    void chatSuccessShouldSendExpectedRequestAndReturnContent() {
        nextStatus.set(200);
        nextBody.set("{\"choices\":[{\"message\":{\"content\":\"这是模型回答\"}}]}");

        String answer = client.chat("你是课程答疑老师", "死锁的四个必要条件是什么？",
                List.of("操作系统二手学习资料 #3（¥31.48）"));

        assertEquals("这是模型回答", answer);
        assertEquals("Bearer sk-test", capturedAuth.get());
        assertEquals("/v1/chat/completions", capturedPath.get());
        String body = capturedBody.get();
        assertTrue(body.contains("\"model\":\"deepseek-chat\""));
        assertTrue(body.contains("你是课程答疑老师"));
        assertTrue(body.contains("可推荐的校内二手资料"));
        assertTrue(body.contains("操作系统二手学习资料 #3（¥31.48）"));
        assertTrue(body.contains("学生问题：死锁的四个必要条件是什么？"));
    }

    @Test
    @DisplayName("401 应提示 AI 服务鉴权失败")
    void chat401ShouldReportAuthFailure() {
        nextStatus.set(401);
        nextBody.set("{\"error\":\"invalid api key\"}");

        BizException ex = assertThrows(BizException.class,
                () -> client.chat("sys", "question", null));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务鉴权失败，请检查 AI_API_KEY 配置", ex.getMessage());
    }

    @Test
    @DisplayName("403 应提示 AI 服务鉴权失败")
    void chat403ShouldReportAuthFailure() {
        nextStatus.set(403);
        nextBody.set("forbidden");

        BizException ex = assertThrows(BizException.class,
                () -> client.chat("sys", "question", null));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务鉴权失败，请检查 AI_API_KEY 配置", ex.getMessage());
    }

    @Test
    @DisplayName("429 应提示请求过于频繁")
    void chat429ShouldReportRateLimit() {
        nextStatus.set(429);
        nextBody.set("too many requests");

        BizException ex = assertThrows(BizException.class,
                () -> client.chat("sys", "question", null));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务请求过于频繁，请稍后重试", ex.getMessage());
    }

    @Test
    @DisplayName("其他非 2xx 状态应提示 AI 服务暂不可用")
    void chat500ShouldReportServiceUnavailable() {
        nextStatus.set(500);
        nextBody.set("internal error");

        BizException ex = assertThrows(BizException.class,
                () -> client.chat("sys", "question", null));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务暂不可用，请稍后重试", ex.getMessage());
    }

    @Test
    @DisplayName("200 但响应不是合法 JSON 应提示返回数据异常")
    void chatInvalidJsonShouldReportParseFailure() {
        nextStatus.set(200);
        nextBody.set("not-a-json");

        BizException ex = assertThrows(BizException.class,
                () -> client.chat("sys", "question", null));

        assertEquals(5001, ex.getCode());
        assertEquals("AI 服务返回数据异常，请稍后重试", ex.getMessage());
    }
}
