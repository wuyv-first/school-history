package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.school.history.common.exception.BusinessException;
import com.school.history.entity.SysConfig;
import com.school.history.mapper.SysConfigMapper;
import com.school.history.service.SysConfigService;
import com.school.history.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统配置业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>配置项以 config_key 唯一，保存时按「键」覆盖式更新，不存在则新增；</li>
 *   <li>仅允许保存预定义的配置键，避免写入无效数据；</li>
 *   <li>前台只下发 is_public = 1 的配置项。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigServiceImpl implements SysConfigService {

    /** 是否公开：是 */
    private static final int PUBLIC_YES = 1;

    /** 允许保存的配置键及说明（顺序即后台表单顺序） */
    private static final Map<String, String> SUPPORTED_KEYS = createSupportedKeys();

    private final SysConfigMapper sysConfigMapper;

    @Override
    public Map<String, String> getPublicConfig() {
        List<SysConfig> configs = sysConfigMapper.selectList(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getIsPublic, PUBLIC_YES)
                .orderByAsc(SysConfig::getId));
        Map<String, String> result = new LinkedHashMap<>();
        configs.forEach(config -> result.put(config.getConfigKey(), config.getConfigValue()));
        return result;
    }

    @Override
    public Map<String, String> getAdminConfig() {
        List<SysConfig> configs = sysConfigMapper.selectList(new LambdaQueryWrapper<SysConfig>()
                .orderByAsc(SysConfig::getId));
        Map<String, String> result = new LinkedHashMap<>();
        configs.forEach(config -> result.put(config.getConfigKey(), config.getConfigValue()));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConfig(Map<String, String> configs) {
        if (configs == null || configs.isEmpty()) {
            throw new BusinessException("配置内容不能为空");
        }

        for (Map.Entry<String, String> entry : configs.entrySet()) {
            String key = entry.getKey() == null ? "" : entry.getKey().trim();
            String value = entry.getValue();
            if (key.isEmpty() || value == null) {
                continue;
            }
            if (!SUPPORTED_KEYS.containsKey(key)) {
                throw new BusinessException("不支持的配置项：" + key);
            }

            SysConfig existing = sysConfigMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                    .eq(SysConfig::getConfigKey, key));
            if (existing == null) {
                SysConfig entity = new SysConfig();
                entity.setConfigKey(key);
                entity.setConfigValue(value.trim());
                entity.setDescription(SUPPORTED_KEYS.get(key));
                entity.setIsPublic(PUBLIC_YES);
                entity.setIsDeleted(0);
                sysConfigMapper.insert(entity);
            } else {
                SysConfig update = new SysConfig();
                update.setId(existing.getId());
                update.setConfigValue(value.trim());
                sysConfigMapper.updateById(update);
            }
        }
        log.info("保存系统配置 | keys={} | 操作人={}", configs.keySet(), SecurityUtils.getCurrentUsername());
    }

    /**
     * 构建受支持的配置键集合。
     */
    private static Map<String, String> createSupportedKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("siteName", "站点名称");
        keys.put("siteIntro", "站点简介");
        keys.put("contactPhone", "联系电话");
        keys.put("contactEmail", "联系邮箱");
        keys.put("address", "校址");
        keys.put("icpNumber", "备案号");
        return java.util.Collections.unmodifiableMap(keys);
    }
}
