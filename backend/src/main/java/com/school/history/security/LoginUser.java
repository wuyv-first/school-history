package com.school.history.security;

import com.school.history.entity.SysUser;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Spring Security 登录用户主体。
 *
 * <p>角色编码转换为权限串：SUPER_ADMIN → ROLE_SUPER_ADMIN，
 * 因此 {@code @PreAuthorize("hasAnyRole('SUPER_ADMIN')")} 可直接命中。</p>
 */
@Getter
public class LoginUser implements UserDetails {

    private static final long serialVersionUID = 1L;

    /** 角色权限前缀 */
    private static final String ROLE_PREFIX = "ROLE_";

    private final Long userId;

    private final String username;

    private final String password;

    private final String nickname;

    private final String avatar;

    /** 账号状态：1-正常 0-禁用 */
    private final Integer status;

    /** 角色编码列表，如 [SUPER_ADMIN] */
    private final List<String> roleCodes;

    public LoginUser(SysUser user, List<String> roleCodes) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.password = user.getPassword();
        this.nickname = user.getNickname();
        this.avatar = user.getAvatar();
        this.status = user.getStatus();
        this.roleCodes = roleCodes == null ? List.of() : roleCodes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roleCodes.stream()
                .map(code -> new SimpleGrantedAuthority(ROLE_PREFIX + code))
                .collect(Collectors.toList());
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Integer.valueOf(1).equals(status);
    }
}
