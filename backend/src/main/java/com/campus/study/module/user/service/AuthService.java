package com.campus.study.module.user.service;

import com.campus.study.module.user.dto.LoginRequest;
import com.campus.study.module.user.dto.RegisterRequest;
import com.campus.study.module.user.vo.LoginVO;

public interface AuthService {

    LoginVO login(LoginRequest request);

    void register(RegisterRequest request);
}
