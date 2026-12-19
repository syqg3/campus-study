package com.campus.study.module.user.service.impl;

import com.campus.study.common.BizException;
import com.campus.study.module.user.dto.LoginRequest;
import com.campus.study.module.user.dto.RegisterRequest;
import com.campus.study.module.user.entity.SysUser;
import com.campus.study.module.user.mapper.SysUserMapper;
import com.campus.study.module.user.vo.LoginVO;
import com.campus.study.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private SysUserMapper userMapper;
    @Mock
    private JwtUtil jwtUtil;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userMapper, jwtUtil);
    }

    private SysUser buildUser(int status, boolean withValidPassword) {
        SysUser user = new SysUser();
        user.setUserId(1025L);
        user.setUsername("ch5demo");
        user.setPassword(encoder.encode(withValidPassword ? "demo123456" : "another-pass"));
        user.setNickname("第五章演示");
        user.setRole(0);
        user.setStatus(status);
        return user;
    }

    private LoginRequest loginRequest() {
        LoginRequest request = new LoginRequest();
        request.setUsername("ch5demo");
        request.setPassword("demo123456");
        return request;
    }

    @Test
    @DisplayName("正确账号密码登录成功并携带角色生成 token")
    void loginShouldReturnTokenAndUserInfo() {
        SysUser user = buildUser(1, true);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(jwtUtil.generate(1025L, "ch5demo", 0)).thenReturn("jwt-token");

        LoginVO vo = authService.login(loginRequest());

        assertEquals("jwt-token", vo.getToken());
        assertEquals(1025L, vo.getUserId());
        assertEquals("第五章演示", vo.getNickname());
        assertEquals(0, vo.getRole());
        verify(jwtUtil).generate(1025L, "ch5demo", 0);
    }

    @Test
    @DisplayName("用户不存在应返回 400 用户名或密码错误")
    void loginWithUnknownUserShouldFail() {
        when(userMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> authService.login(loginRequest()));
        assertEquals(400, ex.getCode());
        assertEquals("用户名或密码错误", ex.getMessage());
        verify(jwtUtil, never()).generate(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("密码错误应返回 400 用户名或密码错误")
    void loginWithWrongPasswordShouldFail() {
        when(userMapper.selectOne(any())).thenReturn(buildUser(1, false));

        BizException ex = assertThrows(BizException.class, () -> authService.login(loginRequest()));
        assertEquals(400, ex.getCode());
        assertEquals("用户名或密码错误", ex.getMessage());
        verify(jwtUtil, never()).generate(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("账号被禁用应返回 403")
    void loginWithDisabledAccountShouldFail() {
        when(userMapper.selectOne(any())).thenReturn(buildUser(0, true));

        BizException ex = assertThrows(BizException.class, () -> authService.login(loginRequest()));
        assertEquals(403, ex.getCode());
        assertEquals("账号已被禁用", ex.getMessage());
        verify(jwtUtil, never()).generate(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("重复用户名注册应返回 400 用户名已存在")
    void registerWithExistingUsernameShouldFail() {
        when(userMapper.selectCount(any())).thenReturn(1L);
        RegisterRequest request = new RegisterRequest();
        request.setUsername("ch5demo");
        request.setPassword("demo123456");

        BizException ex = assertThrows(BizException.class, () -> authService.register(request));
        assertEquals(400, ex.getCode());
        assertEquals("用户名已存在", ex.getMessage());
        verify(userMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("新用户注册应加密密码并设置默认普通用户角色")
    void registerShouldEncodePasswordAndSetDefaults() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newstudent");
        request.setPassword("pass123456");
        request.setNickname("新同学");
        request.setStudentNo("2023444319");
        request.setCollege("智能科技学院");
        request.setMajor("软件工程");
        request.setGrade(4);

        authService.register(request);

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(captor.capture());
        SysUser saved = captor.getValue();
        assertEquals("newstudent", saved.getUsername());
        assertEquals("新同学", saved.getNickname());
        assertEquals(0, saved.getRole());
        assertEquals(1, saved.getStatus());
        assertEquals(new BigDecimal("5.00"), saved.getCreditScore());
        assertNotEquals("pass123456", saved.getPassword());
        assertTrue(encoder.matches("pass123456", saved.getPassword()));
    }
}
