package com.school.history.service;

import java.util.Map;

/**
 * 系统配置业务接口。
 *
 * <p>配置以「键 - 值」形式存储：前台只读取公开项，后台可读取与批量保存全部项。</p>
 */
public interface SysConfigService {

    /**
     * 前台公开配置。
     *
     * @return 配置键值对，仅包含 is_public = 1 的配置项
     */
    Map<String, String> getPublicConfig();

    /**
     * 后台配置（全部公开项，按配置键排序）。
     *
     * @return 配置键值对
     */
    Map<String, String> getAdminConfig();

    /**
     * 批量保存配置（覆盖式更新已有键，未知键拒绝保存）。
     *
     * @param configs 配置键值对，键为空或值为 null 的条目会被忽略
     */
    void updateConfig(Map<String, String> configs);
}
