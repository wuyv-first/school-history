package com.school.history.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文件上传配置（对象存储）。
 *
 * <p>全部取值来自环境变量，application.yml 只保留占位符；<b>服务端不落本地磁盘</b>，
 * 图片一律直传对象存储（七牛云 / 腾讯云 COS），数据库只保存访问地址。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /** 存储提供方：qiniu / cos / none（none 表示未接入，上传接口返回明确的配置缺失提示） */
    private String provider = "none";

    /** 单个文件大小上限（字节），默认 5MB */
    private long maxSize = 5L * 1024 * 1024;

    /** 一次多图上传的最大数量 */
    private int maxCount = 9;

    /** 允许的图片扩展名（小写，不含点） */
    private List<String> allowedExtensions = List.of("jpg", "jpeg", "png", "gif", "webp");

    /** 七牛云配置 */
    private Qiniu qiniu = new Qiniu();

    /** 腾讯云 COS 配置 */
    private Cos cos = new Cos();

    /**
     * 七牛云参数。
     */
    @Data
    public static class Qiniu {

        /** AccessKey（AK） */
        private String accessKey;

        /** SecretKey（SK） */
        private String secretKey;

        /** 存储空间名称 */
        private String bucket;

        /** 外链访问域名，例如 https://cdn.example.com */
        private String domain;

        /** 上传入口地址，默认华东区 */
        private String uploadUrl = "https://upload.qiniup.com";

        /** 上传凭证有效期（秒） */
        private long expireSeconds = 3600L;
    }

    /**
     * 腾讯云 COS 参数。
     */
    @Data
    public static class Cos {

        /** SecretId */
        private String secretId;

        /** SecretKey */
        private String secretKey;

        /** 存储桶名称，需带 APPID，例如 history-1250000000 */
        private String bucket;

        /** 存储桶地域，例如 ap-guangzhou */
        private String region = "ap-guangzhou";

        /** 访问域名，例如 https://history-1250000000.cos.ap-guangzhou.myqcloud.com */
        private String domain;

        /** 签名有效期（秒） */
        private long expireSeconds = 3600L;
    }
}
