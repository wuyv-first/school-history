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
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 腾讯云 COS 对象存储实现（不依赖官方 SDK）。
 *
 * <p>流程：按 COS 签名规范生成 Authorization（q-sign-algorithm=sha1 系列）→
 * 以 PUT Object 直传文件字节 → 成功后拼装访问地址。服务端不落本地磁盘。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.upload", name = "provider", havingValue = "cos")
public class CosFileStorageServiceImpl implements FileStorageService {

    private static final String HMAC_SHA1 = "HmacSHA1";

    private static final String SHA1 = "SHA-1";

    private static final String HEADER_HOST = "host";

    private static final String HTTP_METHOD = "put";

    private final UploadProperties uploadProperties;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public String upload(MultipartFile file, String objectKey) {
        UploadProperties.Cos cos = uploadProperties.getCos();
        checkConfig(cos);

        String host = cos.getBucket() + ".cos." + cos.getRegion() + ".myqcloud.com";
        String encodedPath = "/" + percentEncode(objectKey);
        String authorization = buildAuthorization(cos, host, encodedPath);
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://" + host + encodedPath))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", authorization)
                .header("Content-Type", resolveContentType(file))
                .PUT(HttpRequest.BodyPublishers.ofByteArray(readBytes(file, objectKey)))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("腾讯云 COS 上传失败 | key={} | status={} | body={}", objectKey, response.statusCode(),
                        response.body());
                throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片上传失败，请稍后重试");
            }
        } catch (IOException e) {
            log.error("腾讯云 COS 上传异常 | key={}", objectKey, e);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片上传失败，请稍后重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片上传被中断，请稍后重试");
        }
        log.info("腾讯云 COS 上传成功 | key={} | size={}", objectKey, file.getSize());

        String domain = cos.getDomain().endsWith("/")
                ? cos.getDomain().substring(0, cos.getDomain().length() - 1) : cos.getDomain();
        return domain + "/" + objectKey;
    }

    /**
     * 校验 COS 必填配置。
     */
    private void checkConfig(UploadProperties.Cos cos) {
        if (isBlank(cos.getSecretId()) || isBlank(cos.getSecretKey())
                || isBlank(cos.getBucket()) || isBlank(cos.getRegion()) || isBlank(cos.getDomain())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR,
                    "腾讯云 COS 未配置：请设置 COS_SECRET_ID / COS_SECRET_KEY / COS_BUCKET / COS_REGION / COS_DOMAIN");
        }
    }

    /**
     * 生成 COS 请求签名。
     *
     * <p>signKey = HMAC-SHA1(secretKey, keyTime)；
     * 待签串 = sha1 + keyTime + SHA1(httpString)；
     * 最终签名 = HMAC-SHA1(signKey, 待签串)。</p>
     */
    private String buildAuthorization(UploadProperties.Cos cos, String host, String encodedPath) {
        long now = System.currentTimeMillis() / 1000;
        String keyTime = now + ";" + (now + cos.getExpireSeconds());
        String signKey = hmacSha1Hex(cos.getSecretKey(), keyTime);

        String headerList = HEADER_HOST;
        String httpString = HTTP_METHOD + "\n" + encodedPath + "\n" + "\n"
                + HEADER_HOST + "=" + percentEncode(host) + "\n";
        String stringToSign = "sha1\n" + keyTime + "\n" + sha1Hex(httpString) + "\n";
        String signature = hmacSha1Hex(signKey, stringToSign);

        return "q-sign-algorithm=sha1"
                + "&q-ak=" + cos.getSecretId()
                + "&q-sign-time=" + keyTime
                + "&q-key-time=" + keyTime
                + "&q-header-list=" + headerList
                + "&q-url-param-list="
                + "&q-signature=" + signature;
    }

    /**
     * 读取文件字节，避免大文件重复读取。
     */
    private byte[] readBytes(MultipartFile file, String objectKey) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            log.error("读取上传文件失败 | key={}", objectKey, e);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "读取上传文件失败，请重试");
        }
    }

    /**
     * RFC 3986 URL 编码（大写十六进制），用于签名与路径。
     */
    private String percentEncode(String value) {
        StringBuilder builder = new StringBuilder();
        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            char ch = (char) (b & 0xFF);
            if ((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')
                    || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                builder.append(ch);
            } else {
                builder.append('%').append(String.format(Locale.ROOT, "%02X", b & 0xFF));
            }
        }
        return builder.toString();
    }

    private String sha1Hex(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA1);
            return HexFormat.of().formatHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("计算 SHA1 失败", e);
        }
    }

    private String hmacSha1Hex(String secret, String content) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA1);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA1));
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("生成 COS 签名失败", e);
        }
    }

    private String resolveContentType(MultipartFile file) {
        String contentType = file.getContentType();
        return (contentType == null || contentType.isBlank()) ? "application/octet-stream" : contentType;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
