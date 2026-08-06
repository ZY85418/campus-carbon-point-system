package com.carbon.app.controller;

import com.carbon.app.service.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException; // 关键：导入IOException包
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/file")
public class FileController {

    @Autowired
    private FileService fileService;

    /**
     * 上传文件
     * POST http://localhost:8080/api/file/upload
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("code", 400);
                errorResponse.put("message", "文件不能为空");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            String filePath = fileService.uploadFile(file);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "文件上传成功");
            response.put("data", Map.of(
                    "filePath", filePath,
                    "fileName", file.getOriginalFilename(),
                    "fileSize", file.getSize()
            ));

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) { // 捕获业务异常
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "文件上传失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (IOException e) { // 单独捕获IO异常（文件操作异常）
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500); // 500表示服务器内部错误
            errorResponse.put("message", "文件保存失败: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 批量上传文件
     * POST http://localhost:8080/api/file/upload-multiple
     */
    @PostMapping("/upload-multiple")
    public ResponseEntity<?> uploadMultipleFiles(@RequestParam("files") MultipartFile[] files) {
        try {
            if (files == null || files.length == 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("code", 400);
                errorResponse.put("message", "请选择文件");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Map<String, Object> results = new HashMap<>();
            int successCount = 0;
            int failCount = 0;
            Map<String, Object> uploadedFiles = new HashMap<>();

            for (MultipartFile file : files) {
                try {
                    String filePath = fileService.uploadFile(file);
                    uploadedFiles.put(file.getOriginalFilename(), filePath);
                    successCount++;
                } catch (RuntimeException | IOException e) { // 捕获单个文件上传的异常
                    uploadedFiles.put(file.getOriginalFilename(), "上传失败: " + e.getMessage());
                    failCount++;
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "文件批量上传完成");
            response.put("data", Map.of(
                    "uploadedFiles", uploadedFiles,
                    "successCount", successCount,
                    "failCount", failCount,
                    "totalCount", files.length
            ));

            return ResponseEntity.ok(response);
        } catch (Exception e) { // 捕获批量上传的全局异常
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "批量上传失败: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}