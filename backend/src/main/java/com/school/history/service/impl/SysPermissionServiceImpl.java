package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.PermissionQueryDTO;
import com.school.history.dto.PermissionSaveDTO;
import com.school.history.entity.SysPermission;
import com.school.history.entity.SysRolePermission;
import com.school.history.mapper.SysPermissionMapper;
import com.school.history.mapper.SysRolePermissionMapper;
import com.school.history.service.SysPermissionService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.MenuVO;
import com.school.history.vo.PermissionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 权限与菜单业务实现。
 *
 * <p>菜单树构建规则：permType 1（目录）/ 2（菜单）参与树形渲染，3（按钮）只作为权限标识下发，
 * 前端用 v-permission 控制按钮显示。</p>
 *
 * <p>删除保护：存在子权限或被角色引用时禁止删除，避免菜单断层与授权悬空。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysPermissionServiceImpl implements SysPermissionService {

    /** 权限类型：目录 */
    private static final int TYPE_DIRECTORY = 1;

    /** 权限类型：菜单 */
    private static final int TYPE_MENU = 2;

    /** 状态：启用 */
    private static final int STATUS_ENABLED = 1;

    /** 树构建的最大层级，用于防御异常数据造成的死循环 */
    private static final int MAX_LEVEL = 10;

    private final SysPermissionMapper sysPermissionMapper;

    private final SysRolePermissionMapper sysRolePermissionMapper;

    @Override
    public PageResult<PermissionVO> page(PermissionQueryDTO query) {
        LambdaQueryWrapper<SysPermission> wrapper = new LambdaQueryWrapper<>();
        String keyword = query.getKeyword() == null ? null : query.getKeyword().trim();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(item -> item.like(SysPermission::getPermName, keyword)
                    .or().like(SysPermission::getPermCode, keyword));
        }
        if (query.getPermType() != null) {
            wrapper.eq(SysPermission::getPermType, query.getPermType());
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysPermission::getStatus, query.getStatus());
        }
        wrapper.orderByAsc(SysPermission::getParentId).orderByAsc(SysPermission::getSort);

        Page<SysPermission> page = sysPermissionMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        List<PermissionVO> records = page.getRecords().stream().map(this::toPermissionVO).collect(Collectors.toList());
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PermissionSaveDTO dto) {
        checkParent(dto.getParentId(), null);
        checkPermCodeDuplicate(dto.getPermCode(), null);

        SysPermission entity = new SysPermission();
        BeanUtils.copyProperties(dto, entity);
        entity.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        entity.setIsDeleted(0);
        sysPermissionMapper.insert(entity);
        log.info("新增权限 | id={} | permCode={} | 操作人={}", entity.getId(), entity.getPermCode(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PermissionSaveDTO dto) {
        getExisting(id);
        checkParent(dto.getParentId(), id);
        checkPermCodeDuplicate(dto.getPermCode(), id);

        SysPermission entity = new SysPermission();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        entity.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        sysPermissionMapper.updateById(entity);
        log.info("编辑权限 | id={} | permCode={} | 操作人={}", id, dto.getPermCode(), SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        Long childCount = sysPermissionMapper.selectCount(new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BusinessException("该权限下还有 " + childCount + " 个子权限，请先删除子权限");
        }
        Long roleRefCount = sysRolePermissionMapper.selectCount(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getPermissionId, id));
        if (roleRefCount != null && roleRefCount > 0) {
            throw new BusinessException("该权限已被 " + roleRefCount + " 个角色引用，请先解除授权");
        }
        sysPermissionMapper.deleteById(id);
        log.info("逻辑删除权限 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        getExisting(id);
        SysPermission entity = new SysPermission();
        entity.setId(id);
        entity.setStatus(status);
        sysPermissionMapper.updateById(entity);
        log.info("切换权限状态 | id={} | status={} | 操作人={}", id, status, SecurityUtils.getCurrentUsername());
    }

    /**
     * 查询未删除的权限，不存在抛 404。
     */
    private SysPermission getExisting(Long id) {
        SysPermission permission = sysPermissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "权限不存在或已删除");
        }
        return permission;
    }

    /**
     * 父级校验：父级必须存在，且不能把自己挂到自己或自己的后代下（防止成环）。
     *
     * @param parentId 目标父级ID，0 表示顶级
     * @param selfId   编辑时的自身ID，新增传 null
     */
    private void checkParent(Long parentId, Long selfId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        if (parentId.equals(selfId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "父级权限不能是自己");
        }
        SysPermission parent = sysPermissionMapper.selectById(parentId);
        if (parent == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "父级权限不存在或已删除");
        }
        if (selfId == null) {
            return;
        }
        // 自底向上溯源，若链路中出现自身说明会形成环
        Long cursor = parent.getParentId();
        int depth = 0;
        while (cursor != null && cursor != 0L && depth++ < MAX_LEVEL) {
            if (cursor.equals(selfId)) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "父级权限不能是自己的子权限");
            }
            SysPermission node = sysPermissionMapper.selectById(cursor);
            if (node == null) {
                break;
            }
            cursor = node.getParentId();
        }
    }

    /**
     * 权限标识唯一性校验。
     *
     * @param excludeId 编辑时排除自身ID；新增传 null
     */
    private void checkPermCodeDuplicate(String permCode, Long excludeId) {
        LambdaQueryWrapper<SysPermission> wrapper = new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getPermCode, permCode);
        if (excludeId != null) {
            wrapper.ne(SysPermission::getId, excludeId);
        }
        Long count = sysPermissionMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "权限标识已存在：" + permCode);
        }
    }

    /**
     * 实体转视图对象（不含子节点）。
     */
    private PermissionVO toPermissionVO(SysPermission permission) {
        PermissionVO vo = new PermissionVO();
        BeanUtils.copyProperties(permission, vo);
        if (vo.getParentId() == null) {
            vo.setParentId(0L);
        }
        return vo;
    }

    @Override
    public List<String> listPermCodesByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return sysPermissionMapper.selectByUserId(userId).stream()
                .map(SysPermission::getPermCode)
                .filter(code -> code != null && !code.isBlank())
                .collect(Collectors.toList());
    }

    @Override
    public List<MenuVO> listMenusByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        List<SysPermission> permissions = sysPermissionMapper.selectByUserId(userId).stream()
                .filter(item -> item.getPermType() != null
                        && (item.getPermType() == TYPE_DIRECTORY || item.getPermType() == TYPE_MENU))
                .collect(Collectors.toList());
        return buildTree(permissions);
    }

    @Override
    public List<MenuVO> listAllPermissionTree() {
        List<SysPermission> permissions = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getPermType)
                .orderByAsc(SysPermission::getSort));
        return buildTree(permissions);
    }

    /**
     * 平铺列表转树：以 parentId = 0 为根，递归挂载子节点。
     */
    private List<MenuVO> buildTree(List<SysPermission> permissions) {
        Map<Long, List<SysPermission>> childrenMap = permissions.stream()
                .collect(Collectors.groupingBy(item -> item.getParentId() == null ? 0L : item.getParentId()));
        List<MenuVO> roots = new ArrayList<>();
        for (SysPermission permission : permissions) {
            long parentId = permission.getParentId() == null ? 0L : permission.getParentId();
            if (parentId == 0L) {
                roots.add(toMenuVO(permission, childrenMap));
            }
        }
        roots.sort(Comparator.comparing(MenuVO::getSort, Comparator.nullsLast(Comparator.naturalOrder())));
        return roots;
    }

    /**
     * 递归构建单个菜单节点。
     */
    private MenuVO toMenuVO(SysPermission permission, Map<Long, List<SysPermission>> childrenMap) {
        MenuVO vo = new MenuVO();
        vo.setId(permission.getId());
        vo.setParentId(permission.getParentId());
        vo.setPermName(permission.getPermName());
        vo.setPermCode(permission.getPermCode());
        vo.setPermType(permission.getPermType());
        vo.setPath(permission.getPath());
        vo.setComponent(permission.getComponent());
        vo.setIcon(permission.getIcon());
        vo.setSort(permission.getSort());

        List<SysPermission> children = childrenMap.getOrDefault(permission.getId(), List.of());
        List<MenuVO> childNodes = children.stream()
                .sorted(Comparator.comparing(SysPermission::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(child -> toMenuVO(child, childrenMap))
                .collect(Collectors.toList());
        vo.setChildren(childNodes);
        return vo;
    }
}
