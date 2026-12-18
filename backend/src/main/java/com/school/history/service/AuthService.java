package com.school.history.service;

import com.school.history.dto.LoginDTO;
import com.school.history.dto.RegisterDTO;
import com.school.history.vo.LoginVO;

/**
 * 认证业务接口：登录、注册。
 */
public interface AuthService {

    /**
     * 登录：校验用户名密码（BCrypt），签发 JWT。
     *
     * @param dto 登录入参
     * @return 令牌与用户信息
     */
    LoginVO login(LoginDTO dto);

    /**
     * 注册：默认赋予普通用户（USER）角色，密码 BCrypt 加密存储。
     *
     * @param dto 注册入参
     * @return 新用户ID
     */
    Long register(RegisterDTO dto);
}
