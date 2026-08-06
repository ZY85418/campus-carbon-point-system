package com.carbon.app.controller;

import com.carbon.app.service.DashboardService;
import com.carbon.app.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private JwtUtil jwtUtil;

    // 从请求头获取用户ID（增加空值校验）
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        // 1. 校验请求头是否存在
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("请求头缺少有效的Authorization令牌");
        }

        // 2. 提取Token
        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new RuntimeException("Token不能为空");
        }

        // 3. 解析用户ID并校验非空
        Long userId = jwtUtil.extractUserId(token);
        if (userId == null) {
            throw new RuntimeException("Token解析失败，无法获取用户ID");
        }

        return userId;
    }

    /**
     * 获取用户首页数据
     * GET http://localhost:8080/api/dashboard/home
     */
    @GetMapping("/home")
    public ResponseEntity<Map<String, Object>> getHomeData(HttpServletRequest request) {
        // 捕获所有异常，包括空指针、业务异常等
        try {
            Long userId = getUserIdFromRequest(request);
            Map<String, Object> homeData = dashboardService.getHomeData(userId);

            // 封装成功响应
            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取首页数据成功");
            response.put("data", homeData);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            // 专门捕获空指针异常，返回具体信息
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "空指针异常：" + (e.getMessage() == null ? "未知空值调用" : e.getMessage()));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (RuntimeException e) {
            // 业务异常
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            // 兜底捕获所有其他异常
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "服务器内部错误：" + e.getMessage());
            // 打印堆栈，方便调试
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 获取今日数据
     * GET http://localhost:8080/api/dashboard/today
     */
    @GetMapping("/today")
    public ResponseEntity<Map<String, Object>> getTodayData(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            Map<String, Object> todayData = dashboardService.getTodayData(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取今日数据成功");
            response.put("data", todayData);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "空指针异常：" + (e.getMessage() == null ? "未知空值调用" : e.getMessage()));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "服务器内部错误：" + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 获取统计数据
     * GET http://localhost:8080/api/dashboard/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getUserStats(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            Map<String, Object> stats = dashboardService.getUserStats(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取统计数据成功");
            response.put("data", stats);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "空指针异常：" + (e.getMessage() == null ? "未知空值调用" : e.getMessage()));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 500);
            errorResponse.put("message", "服务器内部错误：" + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
}