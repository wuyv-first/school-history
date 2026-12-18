package com.school.history.service.impl;

import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.ResultCode;
import com.school.history.config.UploadProperties;
import com.school.history.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

/**
 * 七牛云对象存储实现（不依赖官方 SDK）。
 *
 * <p>流程：按七牛上传凭证规范用 HMAC-SHA1 生成 uploadToken →
 * 以 multipart/form-data（token、key、file）POST 到上传入口 → 成功后拼装外链地址。</p>
 *
 * <p>凭证格式：{@code accessKey:urlsafe_base64(HMAC-SHA1(secretKey, putPolicy)):urlsafe_base64(putPolicy)}</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.upload", name = "provider", havingValue = "qiniu")
public class QiniuFileStorageServiceImpl implements FileStorageService {

    private static final String HMAC_SHA1 = "HmacSHA1";

    private static final String FIELD_TOKEN = "token";

    private static final String FIELD_KEY = "key";

    private static final String FIELD_FILE = "file";

    private final UploadProperties uploadProperties;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public String upload(MultipartFile file, String objectKey) {
        UploadProperties.Qiniu qiniu = uploadProperties.getQiniu();
        checkConfig(qiniu);

        String token = buildUploadToken(qiniu, objectKey);
        HttpRequest request = buildMultipartRequest(qiniu, file, objectKey, token);
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("七牛云上传失败 | key={} | status={} | body={}", objectKey, response.statusCode(),
                        response.body());
                throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片上传失败，请稍后重试");
            }
        } catch (IOException e) {
            log.error("七牛云上传异常 | key={}", objectKey, e);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片上传失败，请稍后重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片上传被中断，请稍后重试");
        }
        log.info("七牛云上传成功 | key={} | size={}", objectKey, file.getSize());
        return joinDomain(qiniu.getDomain(), objectKey);
    }

    /**
     * 校验七牛云必填配置，缺失时给出明确提示。
     */
    private void checkConfig(UploadProperties.Qiniu qiniu) {
        if (isBlank(qiniu.getAccessKey()) || isBlank(qiniu.getSecretKey())
                || isBlank(qiniu.getBucket()) || isBlank(qiniu.getDomain())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    "七牛云存储未配置：请设置 QINIU_ACCESS_KEY / QINIU_SECRET_KEY / QINIU_BUCKET / QINIU_DOMAIN");
        }
    }

    /**
     * 生成七牛上传凭证（uploadToken）。
     */
    private String buildUploadToken(UploadProperties.Qiniu qiniu, String objectKey) {
        long deadline = System.currentTimeMillis() / 1000 + qiniu.getExpireSeconds();
        String putPolicy = "{\"scope\":\"" + qiniu.getBucket() + ":" + objectKey + "\",\"deadline\":" + deadline + "}";
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String encodedPolicy = encoder.encodeToString(putPolicy.getBytes(StandardCharsets.UTF_8));
        String encodedSign = encoder.encodeToString(
                hmacSha1(qiniu.getSecretKey(), encodedPolicy.getBytes(StandardCharsets.UTF_8)));
        return qiniu.getAccessKey() + ":" + encodedSign + ":" + encodedPolicy;
    }

    /**
     * 组装 multipart/form-data 上传请求。
     */
    private HttpRequest buildMultipartRequest(UploadProperties.Qiniu qiniu, MultipartFile file,
                                              String objectKey, String token) {
        String boundary = "----SchoolHistory" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try {
            writeFormField(body, boundary, FIELD_TOKEN, token);
            writeFormField(body, boundary, FIELD_KEY, objectKey);

            String fileName = sanitizeFileName(file.getOriginalFilename());
            body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(("Content-Disposition: form-data; name=\"" + FIELD_FILE + "\"; filename=\"" + fileName
                    + "\"\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(("Content-Type: " + resolveContentType(file) + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(file.getBytes());
            body.write("\r\n".getBytes(StandardCharsets.UTF_8));
            body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.error("读取上传文件失败 | key={}", objectKey, e);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "读取上传文件失败，请重试");
        }
        return HttpRequest.newBuilder(URI.create(qiniu.getUploadUrl()))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();
    }

    /**
     * 写入一个普通表单字段。
     */
    private void writeFormField(ByteArrayOutputStream body, String boundary, String name, String value)
            throws IOException {
        body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8));
        body.write(value.getBytes(StandardCharsets.UTF_8));
        body.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    /**
     * HMAC-SHA1 签名。
     */
    private byte[] hmacSha1(String secret, byte[] content) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA1);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA1));
            return mac.doFinal(content);
        } catch (Exception e) {
            throw new IllegalStateException("生成七牛上传凭证失败", e);
        }
    }

    /**
     * 文件名只保留最后一段，避免 header 注入。
     */
    private String sanitizeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return FIELD_FILE;
        }
        String name = originalFilename.replace('\\', '/');
        int index = name.lastIndexOf('/');
        return index >= 0 ? name.substring(index + 1) : name;
    }

    /**
     * 解析文件内容类型，缺省按二进制流处理。
     */
    private String resolveContentType(MultipartFile file) {
        String contentType = file.getContentType();
        return (contentType == null || contentType.isBlank()) ? "application/octet-stream" : contentType;
    }

    /**
     * 拼接外链地址，兼容域名结尾带斜杠的情况。
     */
    private String joinDomain(String domain, String objectKey) {
        String base = domain.endsWith("/") ? domain.substring(0, domain.length() - 1) : domain;
        return base + "/" + objectKey;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
