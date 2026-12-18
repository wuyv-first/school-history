package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.RoleQueryDTO;
import com.school.history.dto.RoleSaveDTO;
import com.school.history.entity.SysPermission;
import com.school.history.entity.SysRole;
import com.school.history.entity.SysRolePermission;
import com.school.history.entity.SysUserRole;
import com.school.history.mapper.SysPermissionMapper;
import com.school.history.mapper.SysRoleMapper;
import com.school.history.mapper.SysRolePermissionMapper;
import com.school.history.mapper.SysUserRoleMapper;
import com.school.history.service.SysRoleService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色业务实现。
 *
 * <p>保护规则（防止系统失去管理入口）：</p>
 * <ol>
 *   <li>SUPER_ADMIN 不可删除、不可禁用；</li>
 *   <li>SUPER_ADMIN 的权限不允许修改（其权限应恒为全集）；</li>
 *   <li>角色编码创建后不可修改；</li>
 *   <li>角色下仍绑定用户时禁止删除，避免用户失去角色。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {

    /** 超级管理员角色编码，系统内置，受保护 */
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    /** 状态：启用 */
    private static final int STATUS_ENABLED = 1;

    /** 状态：禁用 */
    private static final int STATUS_DISABLED = 0;

    private final SysRoleMapper sysRoleMapper;

    private final SysUserRoleMapper sysUserRoleMapper;

    private final SysRolePermissionMapper sysRolePermissionMapper;

    private final SysPermissionMapper sysPermissionMapper;

    @Override
    public PageResult<RoleVO> page(RoleQueryDTO query) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        String keyword = query.getKeyword() == null ? null : query.getKeyword().trim();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(item -> item.like(SysRole::getRoleName, keyword).or().like(SysRole::getRoleCode, keyword));
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysRole::getStatus, query.getStatus());
        }
        wrapper.orderByAsc(SysRole::getSort).orderByAsc(SysRole::getId);

        Page<SysRole> page = sysRoleMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<RoleVO> records = new ArrayList<>(page.getRecords().size());
        for (SysRole role : page.getRecords()) {
            RoleVO vo = toVO(role);
            // 授权回显：该角色已分配的权限ID
            vo.setPermissionIds(sysRolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                            .eq(SysRolePermission::getRoleId, role.getId())).stream()
                    .map(SysRolePermission::getPermissionId).distinct().collect(Collectors.toList()));
            // 删除保护提示：绑定用户数
            vo.setUserCount(sysUserRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getRoleId, role.getId())));
            records.add(vo);
        }
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<RoleVO> listEnabledRoles() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getStatus, STATUS_ENABLED)
                        .orderByAsc(SysRole::getSort)).stream()
                .map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(RoleSaveDTO dto) {
        String roleCode = dto.getRoleCode().trim().toUpperCase();
        Long exists = sysRoleMapper.selectCount(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, roleCode));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "角色编码已存在：" + roleCode);
        }

        SysRole role = new SysRole();
        role.setRoleCode(roleCode);
        role.setRoleName(dto.getRoleName());
        role.setDescription(dto.getDescription());
        role.setSort(dto.getSort() == null ? 0 : dto.getSort());
        role.setStatus(dto.getStatus());
        role.setIsDeleted(0);
        sysRoleMapper.insert(role);
        log.info("新增角色 | id={} | roleCode={} | 操作人={}", role.getId(), roleCode, SecurityUtils.getCurrentUsername());
        return role.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, RoleSaveDTO dto) {
        SysRole existing = getExisting(id);
        // 角色编码不可修改：入参中的 roleCode 仅做格式校验，不参与更新
        if (ROLE_SUPER_ADMIN.equals(existing.getRoleCode()) && Integer.valueOf(STATUS_DISABLED).equals(dto.getStatus())) {
            throw new BusinessException("超级管理员角色不可禁用");
        }
        SysRole update = new SysRole();
        update.setId(id);
        update.setRoleName(dto.getRoleName());
        update.setDescription(dto.getDescription());
        update.setSort(dto.getSort());
        update.setStatus(dto.getStatus());
        sysRoleMapper.updateById(update);
        log.info("编辑角色 | id={} | roleCode={} | 操作人={}", id, existing.getRoleCode(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysRole existing = getExisting(id);
        if (ROLE_SUPER_ADMIN.equals(existing.getRoleCode())) {
            throw new BusinessException("超级管理员角色不可删除");
        }
        Long userCount = sysUserRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, id));
        if (userCount != null && userCount > 0) {
            throw new BusinessException("该角色下还有 " + userCount + " 个用户，无法删除");
        }
        // 逻辑删除角色，并同步解除其权限关联，避免残留授权
        sysRoleMapper.deleteById(id);
        sysRolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        log.info("逻辑删除角色 | id={} | roleCode={} | 操作人={}", id, existing.getRoleCode(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        SysRole existing = getExisting(id);
        if (ROLE_SUPER_ADMIN.equals(existing.getRoleCode()) && Integer.valueOf(STATUS_DISABLED).equals(status)) {
            throw new BusinessException("超级管理员角色不可禁用");
        }
        SysRole update = new SysRole();
        update.setId(id);
        update.setStatus(status);
        sysRoleMapper.updateById(update);
        log.info("切换角色状态 | id={} | status={} | 操作人={}", id, status, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long id, List<Long> permissionIds) {
        SysRole existing = getExisting(id);
        if (ROLE_SUPER_ADMIN.equals(existing.getRoleCode())) {
            throw new BusinessException("超级管理员角色的权限不可修改，其权限恒为全部权限");
        }
        List<Long> distinctIds = permissionIds.stream().filter(pid -> pid != null).distinct().collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "至少选择一个权限");
        }
        Long validCount = sysPermissionMapper.selectCount(new LambdaQueryWrapper<SysPermission>()
                .in(SysPermission::getId, distinctIds)
                .eq(SysPermission::getStatus, STATUS_ENABLED));
        if (validCount == null || validCount.intValue() != distinctIds.size()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "存在无效或已停用的权限ID");
        }
        assignPermissionRelations(id, distinctIds);
        log.info("分配角色权限 | roleId={} | permissionCount={} | 操作人={}", id, distinctIds.size(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    public List<Long> checkAndNormalizeRoleIds(List<Long> roleIds) {
        List<Long> distinctIds = roleIds.stream().filter(id -> id != null).distinct().collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "至少选择一个角色");
        }
        Long count = sysRoleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .in(SysRole::getId, distinctIds)
                .eq(SysRole::getStatus, STATUS_ENABLED));
        if (count == null || count.intValue() != distinctIds.size()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "存在无效或已停用的角色ID");
        }
        return distinctIds;
    }

    /* ==================== 私有方法 ==================== */

    /**
     * 查询未删除的角色，不存在抛 404。
     */
    private SysRole getExisting(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在或已删除");
        }
        return role;
    }

    /**
     * 覆盖式分配权限：先逻辑删除旧授权，再逐条授予（复用已删除行，避免唯一键冲突）。
     */
    private void assignPermissionRelations(Long roleId, List<Long> permissionIds) {
        sysRolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        for (Long permissionId : permissionIds) {
            sysRolePermissionMapper.insertOrRevive(roleId, permissionId);
        }
    }

    /**
     * 实体转视图对象。
     */
    private RoleVO toVO(SysRole role) {
        RoleVO vo = new RoleVO();
        BeanUtils.copyProperties(role, vo);
        return vo;
    }
}
