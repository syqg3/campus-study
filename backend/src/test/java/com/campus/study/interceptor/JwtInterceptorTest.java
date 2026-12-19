package com.campus.study.interceptor;

import com.campus.study.common.BizException;
import com.campus.study.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.method.HandlerMethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtInterceptorTest {

    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private HandlerMethod handler;
    @Mock
    private Claims claims;

    private JwtInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new JwtInterceptor(jwtUtil);
    }

    @Test
    @DisplayName("非 Controller 方法直接放行")
    void nonHandlerMethodShouldPassThrough() {
        assertTrue(interceptor.preHandle(request, response, new Object()));
        verifyNoInteractions(jwtUtil, request);
    }

    @Test
    @DisplayName("OPTIONS 预检请求直接放行")
    void optionsRequestShouldPassThrough() {
        when(request.getMethod()).thenReturn("OPTIONS");

        assertTrue(interceptor.preHandle(request, response, handler));
        verify(jwtUtil, never()).parse("anything");
    }

    @Test
    @DisplayName("缺少 Authorization 头应返回 401")
    void missingAuthorizationHeaderShouldThrow401() {
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Authorization")).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> interceptor.preHandle(request, response, handler));
        assertEquals(401, ex.getCode());
        assertEquals("未登录或登录已过期", ex.getMessage());
    }

    @Test
    @DisplayName("Authorization 非 Bearer 格式应返回 401")
    void nonBearerHeaderShouldThrow401() {
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Authorization")).thenReturn("Basic abc");

        BizException ex = assertThrows(BizException.class,
                () -> interceptor.preHandle(request, response, handler));
        assertEquals(401, ex.getCode());
    }

    @Test
    @DisplayName("token 解析失败应返回 401")
    void invalidTokenShouldThrow401() {
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Authorization")).thenReturn("Bearer bad-token");
        when(jwtUtil.parse("bad-token")).thenThrow(new RuntimeException("expired"));

        BizException ex = assertThrows(BizException.class,
                () -> interceptor.preHandle(request, response, handler));
        assertEquals(401, ex.getCode());
    }

    @Test
    @DisplayName("合法 token 应写入 userId、username 与 role 属性")
    void validTokenShouldSetRequestAttributes() {
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Authorization")).thenReturn("Bearer good-token");
        when(jwtUtil.parse("good-token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("1025");
        when(claims.get("username", String.class)).thenReturn("ch5demo");
        when(claims.get("role")).thenReturn(1);

        assertTrue(interceptor.preHandle(request, response, handler));

        verify(request).setAttribute(JwtInterceptor.ATTR_USER_ID, 1025L);
        verify(request).setAttribute(JwtInterceptor.ATTR_USERNAME, "ch5demo");
        verify(request).setAttribute(JwtInterceptor.ATTR_ROLE, 1);
    }

    @Test
    @DisplayName("旧 token 无 role 声明时按普通用户 role=0 处理")
    void legacyTokenWithoutRoleShouldDefaultToZero() {
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Authorization")).thenReturn("Bearer legacy-token");
        when(jwtUtil.parse("legacy-token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("1025");
        when(claims.get("username", String.class)).thenReturn("ch5demo");
        when(claims.get("role")).thenReturn(null);

        assertTrue(interceptor.preHandle(request, response, handler));

        verify(request).setAttribute(JwtInterceptor.ATTR_ROLE, 0);
    }
}
