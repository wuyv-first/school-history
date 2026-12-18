package com.school.history.service.impl;

import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.ResultCode;
import com.school.history.service.FileStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 未接入对象存储时的兜底实现。
 *
 * <p>默认 {@code app.upload.provider=none}，此时上传接口返回业务错误提示而不是写入本地磁盘，
 * 避免"看起来成功、实际文件落在服务器磁盘"的隐患。</p>
 */
@Service
@ConditionalOnProperty(prefix = "app.upload", name = "provider", havingValue = "none", matchIfMissing = true)
public class DisabledFileStorageServiceImpl implements FileStorageService {

    @Override
    public String upload(MultipartFile file, String objectKey) {
        throw new BusinessException(ResultCode.BUSINESS_ERROR,
                "文件存储未配置：请设置 UPLOAD_PROVIDER（qiniu 或 cos）及对应对象存储密钥");
    }
}
