package com.carbon.app.controller;

import com.carbon.app.entity.Task;
import com.carbon.app.service.FileService;
import com.carbon.app.service.TaskService;
import com.carbon.app.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 核心跨域配置：解决前端localhost:5173访问后端8080的跨域问题
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
@RestController
@RequestMapping("/api/task")
public class TaskController {

    @Autowired
    private TaskService taskService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private FileService fileService;

    // 从请求头的Token中解析用户ID
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtUtil.extractUserId(token);
        }
        throw new RuntimeException("未授权访问，请先登录");
    }

    // ========== 新增：从Token解析用户角色 ==========
    private String getUserRoleFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtUtil.extractRole(token);
        }
        throw new RuntimeException("未授权访问，请先登录");
    }

    // ========== 新增：校验是否为管理员 ==========
    private void checkAdminRole(HttpServletRequest request) {
        String role = getUserRoleFromRequest(request);
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("无管理员权限，禁止操作");
        }
    }

    // ========== 1. 新增：获取所有任务（关联用户状态）【关键接口】 ==========
    /**
     * 获取所有任务并关联当前用户的完成状态
     * GET http://localhost:8080/api/task/all-with-user-status
     */
    @GetMapping("/all-with-user-status")
    public ResponseEntity<?> getAllTasksWithUserStatus(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            // 调用service获取关联用户状态的任务列表
            List<Map<String, Object>> tasks = taskService.getTasksWithUserStatus(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取任务成功");
            response.put("data", tasks);
            response.put("total", tasks.size());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // ========== 2. 原有接口：无路径参数的放在前面 ==========
    /**
     * 获取所有活跃任务
     * GET http://localhost:8080/api/task/all
     */
    @GetMapping("/all")
    public ResponseEntity<?> getAllActiveTasks() {
        try {
            List<Task> tasks = taskService.getAllActiveTasks();

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", tasks);
            response.put("total", tasks.size());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 获取用户任务状态
     * GET http://localhost:8080/api/task/my-status
     */
    @GetMapping("/my-status")
    public ResponseEntity<?> getUserTaskStatus(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            Map<String, Object> status = taskService.getUserTaskStatus(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", status);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 获取推荐任务
     * GET http://localhost:8080/api/task/recommended
     */
    @GetMapping("/recommended")
    public ResponseEntity<?> getRecommendedTasks(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            List<Task> tasks = taskService.getRecommendedTasks(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", tasks);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 搜索任务
     * GET http://localhost:8080/api/task/search?keyword=xxx
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchTasks(@RequestParam String keyword) {
        try {
            List<Task> allTasks = taskService.getAllActiveTasks();
            List<Task> filteredTasks = allTasks.stream()
                    .filter(task -> task.getTitle().contains(keyword) ||
                            (task.getDescription() != null && task.getDescription().contains(keyword)))
                    .toList();

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "搜索成功");
            response.put("data", filteredTasks);
            response.put("total", filteredTasks.size());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 获取待审核任务（管理员）
     * GET http://localhost:8080/api/task/pending
     */
    @GetMapping("/pending")
    public ResponseEntity<?> getPendingTasks(HttpServletRequest request) {
        try {
            // 新增：先校验管理员权限
            checkAdminRole(request);

            Long adminId = getUserIdFromRequest(request);
            List<Map<String, Object>> pendingTasks = taskService.getPendingTasks(adminId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", pendingTasks);
            response.put("total", pendingTasks.size());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 创建任务（管理员）
     * POST http://localhost:8080/api/task/create
     */
    @PostMapping("/create")
    public ResponseEntity<?> createTask(@RequestBody Task task, HttpServletRequest request) { // 新增request参数
        try {
            // 1. 校验管理员权限
            checkAdminRole(request);
            // 2. 获取管理员ID
            Long adminId = getUserIdFromRequest(request);
            // 3. 调用service（传入adminId）
            Task createdTask = taskService.createTask(task, adminId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "任务创建成功");
            response.put("data", createdTask);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 完成任务
     * POST http://localhost:8080/api/task/complete/{taskId}
     */
    @PostMapping("/complete/{taskId}")
    public ResponseEntity<?> completeTask(
            @PathVariable Long taskId,
            @RequestParam(required = false) String proofImage,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            Map<String, Object> result = taskService.completeTask(userId, taskId, proofImage);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "任务提交成功，等待审核"); // 调整提示：明确进入审核
            response.put("data", result);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 审核任务（管理员）
     * POST http://localhost:8080/api/task/review/{userTaskId}
     */
    @PostMapping("/review/{userTaskId}")
    public ResponseEntity<?> reviewTask(
            @PathVariable Long userTaskId,
            @RequestBody Map<String, Object> reviewData,
            HttpServletRequest request) {
        try {
            // 新增：先校验管理员权限
            checkAdminRole(request);

            Long adminId = getUserIdFromRequest(request);

            Object approvedObj = reviewData.get("approved");
            if (approvedObj == null || !(approvedObj instanceof Boolean)) {
                throw new RuntimeException("请指定审核结果（approved必须为布尔值）");
            }
            Boolean approved = (Boolean) approvedObj;

            String remark = (String) reviewData.get("remark");
            if (remark == null) {
                remark = approved ? "审核通过" : "审核拒绝";
            }

            Map<String, Object> result = taskService.reviewTask(adminId, userTaskId, approved, remark);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", approved ? "审核通过" : "审核拒绝");
            response.put("data", result);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 完成任务（支持文件上传）
     * POST http://localhost:8080/api/task/complete-with-file/{taskId}
     */
    @PostMapping("/complete-with-file/{taskId}")
    public ResponseEntity<?> completeTaskWithFile(
            @PathVariable Long taskId,
            @RequestParam(value = "file", required = false) MultipartFile file,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            String proofImage = null;

            if (file != null && !file.isEmpty()) {
                proofImage = fileService.uploadFile(file);
            }

            Map<String, Object> result = taskService.completeTask(userId, taskId, proofImage);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "任务提交成功，等待审核"); // 调整提示
            response.put("data", result);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "业务异常：" + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (IOException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "文件上传失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 批量完成任务（支持文件上传）
     * POST http://localhost:8080/api/task/complete-batch-with-file
     */
    @PostMapping("/complete-batch-with-file")
    public ResponseEntity<?> completeTasksBatchWithFile(
            @RequestParam("taskIds") List<Long> taskIds,
            @RequestParam(value = "files", required = false) MultipartFile[] files,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);

            if (taskIds == null || taskIds.isEmpty()) {
                throw new RuntimeException("请选择要完成的任务");
            }

            String proofImage = null;
            if (files != null && files.length > 0) {
                MultipartFile firstFile = files[0];
                if (firstFile != null && !firstFile.isEmpty()) {
                    proofImage = fileService.uploadFile(firstFile);
                }
            }

            Map<String, Object> result = taskService.completeTasksBatch(userId, taskIds, proofImage);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "批量提交成功，等待审核"); // 调整提示
            response.put("data", result);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "业务异常：" + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (IOException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "文件上传失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 批量完成任务
     * POST http://localhost:8080/api/task/complete-batch
     */
    @PostMapping("/complete-batch")
    public ResponseEntity<?> completeTasksBatch(
            @RequestBody Map<String, Object> requestData,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);

            @SuppressWarnings("unchecked")
            List<Long> taskIds = (List<Long>) requestData.get("taskIds");
            String proofImage = (String) requestData.get("proofImage");

            if (taskIds == null || taskIds.isEmpty()) {
                throw new RuntimeException("请选择要完成的任务");
            }

            Map<String, Object> result = taskService.completeTasksBatch(userId, taskIds, proofImage);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "批量提交成功，等待审核"); // 调整提示
            response.put("data", result);

            return ResponseEntity.ok(response);
        } catch (ClassCastException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "参数格式错误：taskIds必须为数字列表");
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // ========== 3. 带路径参数的接口：放在最后 ==========
    /**
     * 获取任务详情
     * GET http://localhost:8080/api/task/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getTaskById(@PathVariable Long id) {
        try {
            Task task = taskService.getTaskById(id);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", task);

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}