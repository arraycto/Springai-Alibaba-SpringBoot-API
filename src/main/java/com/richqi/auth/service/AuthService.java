package com.richqi.auth.service;

import com.richqi.auth.dto.LoginDTO;
import com.richqi.auth.dto.RegisterDTO;
import com.richqi.auth.vo.LoginVO;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 用户登录
     *
     * @param loginDTO 登录请求参数
     * @return 登录结果
     */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 用户注册
     *
     * @param registerDTO 注册请求参数
     */
    void register(RegisterDTO registerDTO);
}