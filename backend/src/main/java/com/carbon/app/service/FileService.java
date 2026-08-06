package com.carbon.app.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException; // 导入IOException包
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileService {

    @Value("${file.upload-dir:./uploads/}")
    private String uploadDir;

    @Value("${file.allowed-extensions:.jpg,.jpeg,.png,.gif,.webp}")
    private String[] allowedExtensions;

    // 上传文件
    public String uploadFile(MultipartFile file) throws IOException {
        // 检查文件是否为空
        if (file.isEmpty()) {
            throw new RuntimeException("文件不能为空");
        }

        // 检查文件大小（最大10MB）
        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            throw new RuntimeException("文件大小不能超过10MB");
        }

        // 检查文件扩展名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new RuntimeException("文件名不能为空");
        }
        String fileExtension = getFileExtension(originalFilename);

        if (!isAllowedExtension(fileExtension)) {
            throw new RuntimeException("不支持的文件类型，只支持: " + String.join(", ", allowedExtensions));
        }

        // 生成唯一文件名
        String uniqueFilename = UUID.randomUUID().toString() + fileExtension;

        // 创建目录（如果不存在）
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // 保存文件
        Path filePath = uploadPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // 返回相对路径
        return "/uploads/" + uniqueFilename;
    }

    // 获取文件扩展名
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".")).toLowerCase();
    }

    // 检查是否允许的扩展名
    private boolean isAllowedExtension(String extension) {
        for (String allowed : allowedExtensions) {
            if (allowed.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    // 删除文件
    public boolean deleteFile(String filePath) {
        try {
            if (filePath == null || filePath.isEmpty()) {
                return false;
            }

            // 移除开头的/uploads/前缀，获取实际文件名
            String filename = filePath.replaceFirst("^/uploads/", "");
            Path fileToDelete = Paths.get(uploadDir, filename);

            if (Files.exists(fileToDelete)) {
                Files.delete(fileToDelete);
                return true;
            }
            return false;
        } catch (IOException e) {
            // 打印异常日志（实际项目中建议使用日志框架）
            System.err.println("删除文件失败: " + e.getMessage());
            return false;
        }
    }
}