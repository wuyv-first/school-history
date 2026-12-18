package com.school.history.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.school.history.entity.SysRole;
import com.school.history.entity.SysUser;
import com.school.history.entity.SysUserRole;
import com.school.history.mapper.SysRoleMapper;
import com.school.history.mapper.SysUserMapper;
import com.school.history.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 登录用户加载服务。
 *
 * <p>供 Spring Security 的 DaoAuthenticationProvider 与 JWT 过滤器共用：
 * 用户名不存在抛 {@link UsernameNotFoundException}（提示与密码错误一致，避免暴露账号是否存在），
 * 账号被禁用抛 {@link DisabledException}。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    /** 状态：正常 */
    private static final int STATUS_NORMAL = 1;

    private final SysUserMapper sysUserMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysUserRoleMapper sysUserRoleMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .last("LIMIT 1"));
        if (user == null) {
            throw new UsernameNotFoundException("用户名或密码错误");
        }
        // 禁用状态不在此处抛异常：交由 DaoAuthenticationProvider 的 preAuthenticationChecks
        // 依据 LoginUser.isEnabled() 抛出 DisabledException，否则会被包装成
        // InternalAuthenticationServiceException，导致登录提示失真。
        return new LoginUser(user, listRoleCodes(user.getId()));
    }

    /**
     * 查询用户的有效角色编码（已删除、停用的角色不计入）。
     */
    public List<String> listRoleCodes(Long userId) {
        List<SysUserRole> relations = sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId));
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> roleIds = relations.stream().map(SysUserRole::getRoleId).distinct().collect(Collectors.toList());
        List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
        return roles.stream()
                .filter(role -> Integer.valueOf(STATUS_NORMAL).equals(role.getStatus()))
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());
    }
}
