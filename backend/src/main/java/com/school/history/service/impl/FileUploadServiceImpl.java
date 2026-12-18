package com.school.history.service.impl;

import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.ResultCode;
import com.school.history.config.UploadProperties;
import com.school.history.service.FileStorageService;
import com.school.history.service.FileUploadService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.UploadResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 图片上传业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>只接受图片（image/* 且扩展名在白名单内），空文件、超限文件、超量批次一律返回参数错误；</li>
 *   <li>对象键按 {@code upload/yyyy/MM/dd/uuid.ext} 生成，天然避免同名覆盖；</li>
 *   <li>字节流直传对象存储，服务端不写本地磁盘，数据库只保存访问地址。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadServiceImpl implements FileUploadService {

    /** 对象键日期目录格式 */
    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    /** 对象键根目录 */
    private static final String ROOT_DIR = "upload/";

    private static final String IMAGE_CONTENT_TYPE_PREFIX = "image/";

    private final UploadProperties uploadProperties;

    private final FileStorageService fileStorageService;

    @Override
    public UploadResultVO uploadImage(MultipartFile file) {
        validate(file);
        return doUpload(file);
    }

    @Override
    public List<UploadResultVO> uploadImages(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请选择要上传的图片");
        }
        if (files.size() > uploadProperties.getMaxCount()) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "一次最多上传 " + uploadProperties.getMaxCount() + " 张图片");
        }
        List<UploadResultVO> results = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            validate(file);
            results.add(doUpload(file));
        }
        return results;
    }

    /**
     * 校验文件：非空、大小、图片类型与扩展名白名单。
     */
    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "上传文件不能为空");
        }
        if (file.getSize() > uploadProperties.getMaxSize()) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "文件大小不能超过 " + uploadProperties.getMaxSize() / (1024 * 1024) + "MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith(IMAGE_CONTENT_TYPE_PREFIX)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "只能上传图片文件");
        }
        String extension = resolveExtension(file.getOriginalFilename());
        if (extension == null || !uploadProperties.getAllowedExtensions().contains(extension)) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "图片格式不支持，仅允许：" + String.join("、", uploadProperties.getAllowedExtensions()));
        }
    }

    /**
     * 生成对象键并直传对象存储。
     */
    private UploadResultVO doUpload(MultipartFile file) {
        String extension = resolveExtension(file.getOriginalFilename());
        String objectKey = ROOT_DIR + LocalDate.now().format(DATE_PATH) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + extension;

        String url = fileStorageService.upload(file, objectKey);

        UploadResultVO vo = new UploadResultVO();
        vo.setUrl(url);
        vo.setObjectKey(objectKey);
        vo.setOriginalName(file.getOriginalFilename());
        vo.setSize(file.getSize());
        vo.setContentType(file.getContentType());
        log.info("图片上传完成 | url={} | size={} | 操作人={}", url, file.getSize(),
                SecurityUtils.getCurrentUsername());
        return vo;
    }

    /**
     * 从原始文件名解析小写扩展名；无扩展名返回 null。
     */
    private String resolveExtension(String originalFilename) {
        if (originalFilename == null) {
            return null;
        }
        int index = originalFilename.lastIndexOf('.');
        if (index < 0 || index == originalFilename.length() - 1) {
            return null;
        }
        return originalFilename.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
