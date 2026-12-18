package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.LoginDTO;
import com.school.history.dto.RegisterDTO;
import com.school.history.entity.SysRole;
import com.school.history.entity.SysUser;
import com.school.history.entity.SysUserRole;
import com.school.history.mapper.SysRoleMapper;
import com.school.history.mapper.SysUserMapper;
import com.school.history.mapper.SysUserRoleMapper;
import com.school.history.security.JwtUtils;
import com.school.history.security.LoginUser;
import com.school.history.service.AuthService;
import com.school.history.service.SysPermissionService;
import com.school.history.vo.LoginVO;
import com.school.history.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>登录由 Spring Security 的 AuthenticationManager 完成 BCrypt 校验，不手写密码比对；</li>
 *   <li>用户名不存在与密码错误返回同一提示「用户名或密码错误」，避免账号枚举；</li>
 *   <li>注册固定赋予 USER 角色，角色由服务端写入，前端无法指定；密码一律 BCrypt 入库。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** 普通用户角色编码 */
    private static final String ROLE_USER = "USER";

    /** 状态：正常 */
    private static final int STATUS_NORMAL = 1;

    private final AuthenticationManager authenticationManager;

    private final JwtUtils jwtUtils;

    private final PasswordEncoder passwordEncoder;

    private final SysUserMapper sysUserMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysUserRoleMapper sysUserRoleMapper;

    private final SysPermissionService sysPermissionService;

    @Override
    public LoginVO login(LoginDTO dto) {
        Authentication authentication;
        try {
            // 交由 DaoAuthenticationProvider 完成用户加载与 BCrypt 密码校验
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
        } catch (DisabledException e) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        } catch (AuthenticationException e) {
            // 用户不存在 / 密码错误 统一提示，避免泄露账号是否存在
            log.warn("登录失败 | username={} | {}", dto.getUsername(), e.getMessage());
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String token = jwtUtils.generateToken(loginUser);

        // 记录最后登录时间（失败不影响登录结果）
        SysUser lastLogin = new SysUser();
        lastLogin.setId(loginUser.getUserId());
        lastLogin.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(lastLogin);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setTokenType("Bearer");
        vo.setExpiresIn(jwtUtils.getExpireSeconds());
        vo.setUserInfo(buildUserInfo(loginUser));
        log.info("登录成功 | userId={} | username={} | roles={}", loginUser.getUserId(),
                loginUser.getUsername(), loginUser.getRoleCodes());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterDTO dto) {
        Long exists = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名已被注册");
        }
        SysRole userRole = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, ROLE_USER)
                .last("LIMIT 1"));
        if (userRole == null) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "系统未初始化普通用户角色，请联系管理员");
        }

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        // 密码统一 BCrypt 加密后入库，数据库中不出现明文
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setStatus(STATUS_NORMAL);
        user.setIsDeleted(0);
        sysUserMapper.insert(user);

        // 注册默认角色固定为 USER
        sysUserRoleMapper.insertOrRevive(user.getId(), userRole.getId());
        log.info("用户注册成功 | userId={} | username={} | role={}", user.getId(), user.getUsername(), ROLE_USER);
        return user.getId();
    }

    /**
     * 组装登录返回的用户信息（角色编码、角色名称、权限标识）。
     */
    private UserInfoVO buildUserInfo(LoginUser loginUser) {
        SysUser user = sysUserMapper.selectById(loginUser.getUserId());
        List<SysUserRole> relations = sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, loginUser.getUserId()));
        List<SysRole> roles = relations.isEmpty() ? Collections.emptyList()
                : sysRoleMapper.selectBatchIds(relations.stream().map(SysUserRole::getRoleId)
                .distinct().collect(Collectors.toList()));

        UserInfoVO vo = new UserInfoVO();
        if (user != null) {
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
            vo.setEmail(user.getEmail());
            vo.setPhone(user.getPhone());
            vo.setStatus(user.getStatus());
            vo.setLastLoginTime(user.getLastLoginTime());
        }
        vo.setRoles(roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList()));
        vo.setRoleNames(roles.stream().map(SysRole::getRoleName).collect(Collectors.toList()));
        vo.setPermissions(sysPermissionService.listPermCodesByUserId(loginUser.getUserId()));
        return vo;
    }
}
