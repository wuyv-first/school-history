package com.school.history.service;

import com.school.history.vo.UploadResultVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 图片上传业务接口。
 *
 * <p>统一在此完成格式、大小、数量校验，再交给 {@link FileStorageService} 直传对象存储；
 * 服务端不落本地磁盘，数据库只保存返回的访问地址。</p>
 */
public interface FileUploadService {

    /**
     * 单图上传。
     *
     * @param file 图片文件
     * @return 访问地址与文件元信息
     */
    UploadResultVO uploadImage(MultipartFile file);

    /**
     * 多图上传（一次最多 9 张，可由配置调整）。
     *
     * @param files 图片文件列表
     * @return 每张图片的访问地址与文件元信息
     */
    List<UploadResultVO> uploadImages(List<MultipartFile> files);
}
