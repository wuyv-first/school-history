package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.AdminUserSaveDTO;
import com.school.history.dto.PasswordUpdateDTO;
import com.school.history.dto.ProfileUpdateDTO;
import com.school.history.dto.UserQueryDTO;
import com.school.history.entity.SysRole;
import com.school.history.entity.SysUser;
import com.school.history.entity.SysUserRole;
import com.school.history.mapper.SysRoleMapper;
import com.school.history.mapper.SysUserMapper;
import com.school.history.mapper.SysUserRoleMapper;
import com.school.history.service.SysPermissionService;
import com.school.history.service.SysRoleService;
import com.school.history.service.SysUserService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.UserInfoVO;
import com.school.history.vo.UserListVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户业务实现。
 *
 * <p>安全规则：</p>
 * <ol>
 *   <li>本人操作（资料 / 密码）一律以 SecurityContext 中的用户ID为准，忽略前端传入的身份参数；</li>
 *   <li>禁止删除或禁用当前登录账号，避免管理员把自己锁在系统外；</li>
 *   <li>不允许修改自己的角色，防止超级管理员误操作导致系统失去唯一管理员；</li>
 *   <li>密码仅以 BCrypt 形式入库，任何接口都不返回密码。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    /** 状态：正常 */
    private static final int STATUS_NORMAL = 1;

    /** 密码最小长度 */
    private static final int PASSWORD_MIN_LENGTH = 6;

    /** 密码最大长度 */
    private static final int PASSWORD_MAX_LENGTH = 32;

    /** 用户名最大长度 */
    private static final int USERNAME_MAX_LENGTH = 50;

    private final SysUserMapper sysUserMapper;

    private final SysUserRoleMapper sysUserRoleMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysRoleService sysRoleService;

    private final SysPermissionService sysPermissionService;

    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<UserListVO> page(UserQueryDTO query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        String keyword = query.getKeyword() == null ? null : query.getKeyword().trim();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(item -> item.like(SysUser::getUsername, keyword).or().like(SysUser::getNickname, keyword));
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, query.getStatus());
        }
        // 按角色筛选：先定位角色，再限定用户ID集合，避免联表分页复杂度
        if (query.getRoleCode() != null && !query.getRoleCode().isBlank()) {
            SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleCode, query.getRoleCode().trim())
                    .last("LIMIT 1"));
            if (role == null) {
                return PageResult.empty();
            }
            List<Long> userIds = sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getRoleId, role.getId())).stream()
                    .map(SysUserRole::getUserId).distinct().collect(Collectors.toList());
            if (userIds.isEmpty()) {
                return PageResult.empty();
            }
            wrapper.in(SysUser::getId, userIds);
        }
        wrapper.orderByDesc(SysUser::getCreateTime).orderByDesc(SysUser::getId);

        Page<SysUser> page = sysUserMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<UserListVO> records = buildListVO(page.getRecords());
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(AdminUserSaveDTO dto) {
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        if (username.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名不能为空");
        }
        if (username.length() > USERNAME_MAX_LENGTH) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名长度不能超过 " + USERNAME_MAX_LENGTH);
        }
        if (dto.getPassword() == null || dto.getPassword().length() < PASSWORD_MIN_LENGTH
                || dto.getPassword().length() > PASSWORD_MAX_LENGTH) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "初始密码长度必须为 6-32 位");
        }
        Long exists = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名已存在：" + username);
        }
        List<Long> roleIds = sysRoleService.checkAndNormalizeRoleIds(dto.getRoleIds());

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setAvatar(dto.getAvatar());
        user.setStatus(dto.getStatus());
        user.setIsDeleted(0);
        sysUserMapper.insert(user);

        assignRoleRelations(user.getId(), roleIds);
        log.info("后台新增用户 | userId={} | username={} | 操作人={}", user.getId(), username,
                SecurityUtils.getCurrentUsername());
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AdminUserSaveDTO dto) {
        SysUser existing = getExisting(id);
        List<Long> roleIds = sysRoleService.checkAndNormalizeRoleIds(dto.getRoleIds());
        // 禁止修改自己的角色，避免超级管理员把自己降权后系统失去管理入口
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (id.equals(currentUserId)) {
            Set<Long> oldRoleIds = Set.copyOf(listRoleIds(id));
            if (!oldRoleIds.equals(Set.copyOf(roleIds))) {
                throw new BusinessException("不能修改自己的角色，请由其他超级管理员操作");
            }
        }

        SysUser update = new SysUser();
        update.setId(id);
        update.setNickname(dto.getNickname());
        update.setEmail(dto.getEmail());
        update.setPhone(dto.getPhone());
        update.setAvatar(dto.getAvatar());
        update.setStatus(dto.getStatus());
        sysUserMapper.updateById(update);

        assignRoleRelations(id, roleIds);
        log.info("后台编辑用户 | userId={} | username={} | 操作人={}", id, existing.getUsername(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (id.equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException("不能删除当前登录账号");
        }
        getExisting(id);
        // 逻辑删除用户，同时逻辑删除其角色关联，避免残留授权
        sysUserMapper.deleteById(id);
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        log.info("逻辑删除用户 | userId={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (id.equals(SecurityUtils.getCurrentUserId()) && Integer.valueOf(0).equals(status)) {
            throw new BusinessException("不能禁用当前登录账号");
        }
        getExisting(id);
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        sysUserMapper.updateById(update);
        log.info("切换用户状态 | userId={} | status={} | 操作人={}", id, status, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, String newPassword) {
        getExisting(id);
        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(update);
        log.info("重置用户密码 | userId={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long id, List<Long> roleIds) {
        getExisting(id);
        List<Long> normalized = sysRoleService.checkAndNormalizeRoleIds(roleIds);
        if (id.equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException("不能修改自己的角色，请由其他超级管理员操作");
        }
        assignRoleRelations(id, normalized);
        log.info("分配用户角色 | userId={} | roleIds={} | 操作人={}", id, normalized, SecurityUtils.getCurrentUsername());
    }

    @Override
    public UserInfoVO getCurrentProfile() {
        SysUser user = getCurrentUser();
        return buildUserInfo(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCurrentProfile(ProfileUpdateDTO dto) {
        SysUser user = getCurrentUser();
        // 只更新允许本人修改的字段，状态/用户名/密码不在此处变更
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setNickname(dto.getNickname());
        update.setEmail(dto.getEmail());
        update.setPhone(dto.getPhone());
        update.setAvatar(dto.getAvatar());
        sysUserMapper.updateById(update);
        log.info("修改个人资料 | userId={}", user.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeCurrentPassword(PasswordUpdateDTO dto) {
        SysUser user = getCurrentUser();
        // 旧密码必须匹配，避免 token 泄漏后被直接改密
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "原密码不正确");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "新密码不能与原密码相同");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        sysUserMapper.updateById(update);
        log.info("修改本人密码 | userId={}", user.getId());
    }

    /* ==================== 私有方法 ==================== */

    /**
     * 查询未删除的用户，不存在抛 404 业务异常。
     */
    private SysUser getExisting(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在或已删除");
        }
        return user;
    }

    /**
     * 获取当前登录用户实体；未登录或已被删除时抛 401。
     */
    private SysUser getCurrentUser() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "未登录或登录状态已过期");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前账号不存在或已删除，请重新登录");
        }
        return user;
    }

    /**
     * 覆盖式分配角色：先逻辑删除全部旧授权，再逐个授予（复用行避免唯一键冲突）。
     */
    private void assignRoleRelations(Long userId, List<Long> roleIds) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        for (Long roleId : roleIds) {
            sysUserRoleMapper.insertOrRevive(userId, roleId);
        }
    }

    /**
     * 查询用户当前角色ID列表。
     */
    private List<Long> listRoleIds(Long userId) {
        return sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId)).stream()
                .map(SysUserRole::getRoleId).distinct().collect(Collectors.toList());
    }

    /**
     * 批量组装用户列表项（角色信息一次性查询，避免逐条查询造成 N+1）。
     */
    private List<UserListVO> buildListVO(List<SysUser> users) {
        if (users.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, SysRole> roleMap = sysRoleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, role -> role, (a, b) -> a));
        List<Long> userIds = users.stream().map(SysUser::getId).collect(Collectors.toList());
        Map<Long, List<Long>> userRoleMap = sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .in(SysUserRole::getUserId, userIds)).stream()
                .collect(Collectors.groupingBy(SysUserRole::getUserId,
                        Collectors.mapping(SysUserRole::getRoleId, Collectors.toList())));

        List<UserListVO> result = new ArrayList<>(users.size());
        for (SysUser user : users) {
            UserListVO vo = new UserListVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setEmail(user.getEmail());
            vo.setPhone(user.getPhone());
            vo.setStatus(user.getStatus());
            vo.setLastLoginTime(user.getLastLoginTime());
            vo.setCreateTime(user.getCreateTime());

            List<Long> roleIds = userRoleMap.getOrDefault(user.getId(), Collections.emptyList());
            vo.setRoleIds(roleIds);
            vo.setRoleNames(roleIds.stream().map(roleMap::get)
                    .filter(role -> role != null).map(SysRole::getRoleName).collect(Collectors.toList()));
            result.add(vo);
        }
        return result;
    }

    /**
     * 组装用户信息视图（角色编码、角色名称、权限标识）。
     */
    private UserInfoVO buildUserInfo(SysUser user) {
        List<Long> roleIds = listRoleIds(user.getId());
        List<SysRole> roles = roleIds.isEmpty() ? Collections.emptyList() : sysRoleMapper.selectBatchIds(roleIds);

        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setStatus(user.getStatus());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setRoles(roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList()));
        vo.setRoleNames(roles.stream().map(SysRole::getRoleName).collect(Collectors.toList()));
        vo.setPermissions(sysPermissionService.listPermCodesByUserId(user.getId()));
        return vo;
    }
}
