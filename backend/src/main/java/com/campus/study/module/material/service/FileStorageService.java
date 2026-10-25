package com.campus.study.module.material.service;

import com.campus.study.common.BizException;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * 学习资料图片上传：校验格式与大小，压缩到最长边 1280px 后保存
 */
@Slf4j
@Service
public class FileStorageService {

    private static final long MAX_SIZE = 5 * 1024 * 1024L;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");

    @Value("${campus.upload.path}")
    private String uploadPath;

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(400, "图片大小不能超过 5MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持 jpg / png / webp 格式的图片");
        }
        File dir = new File(uploadPath);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("上传目录创建失败");
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ".jpg";
        File target = new File(dir, name);
        try {
            BufferedImage source = ImageIO.read(file.getInputStream());
            if (source == null) {
                throw new BizException(400, "图片文件已损坏或无法识别");
            }
            Thumbnails.of(source).size(1280, 1280).outputFormat("jpg").outputQuality(0.85).toFile(target);
        } catch (IOException e) {
            log.error("图片压缩保存失败", e);
            throw new BizException("图片上传失败，请稍后重试");
        }
        return "/uploads/" + name;
    }
}
