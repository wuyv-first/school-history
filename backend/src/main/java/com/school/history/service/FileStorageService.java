package com.school.history.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 对象存储抽象：屏蔽七牛云与腾讯云 COS 的差异。
 *
 * <p>实现类由 {@code app.upload.provider} 配置激活（qiniu / cos），
 * 未配置时由 {@code DisabledFileStorageServiceImpl} 兜底并给出明确的配置缺失提示；
 * 服务端<b>不做本地落盘</b>，只把字节流直传对象存储。</p>
 */
public interface FileStorageService {

    /**
     * 上传文件到对象存储。
     *
     * @param file      待上传文件
     * @param objectKey 对象键（不含域名，形如 upload/2026/12/15/uuid.png）
     * @return 可公网访问的文件地址
     */
    String upload(MultipartFile file, String objectKey);
}
