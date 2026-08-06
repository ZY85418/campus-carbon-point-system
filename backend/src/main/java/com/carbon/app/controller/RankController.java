package com.carbon.app.controller;

import com.carbon.app.service.RankService;
import com.carbon.app.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/rank")
public class RankController {

    @Autowired
    private RankService rankService;

    @Autowired
    private JwtUtil jwtUtil; // 若需要从Token获取userId，添加此依赖

    // 从Token提取userId（可选，用于/my接口自动获取）
    private Long getUserIdFromToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtUtil.extractUserId(token);
        }
        return null;
    }

    /**
     * 获取总排行榜
     * GET http://localhost:8080/api/rank/total
     */
    @GetMapping("/total")
    public ResponseEntity<Map<String, Object>> getTotalRank(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            // 分页参数校验
            if (page < 1) {
                page = 1;
            }
            if (size < 1 || size > 100) {
                size = 20;
            }

            Map<String, Object> rankData = rankService.getTotalRank(page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取总排名成功");
            response.put("data", rankData);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            if (e.getMessage() == null) {
                errorResponse.put("message", "空指针异常：排名数据为空");
            } else {
                errorResponse.put("message", "空指针异常：" + e.getMessage());
            }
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
     * 获取周榜
     * GET http://localhost:8080/api/rank/weekly
     */
    @GetMapping("/weekly")
    public ResponseEntity<Map<String, Object>> getWeeklyRank(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            if (page < 1) {
                page = 1;
            }
            if (size < 1 || size > 100) {
                size = 20;
            }

            Map<String, Object> rankData = rankService.getWeeklyRank(page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取周排名成功");
            response.put("data", rankData);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            if (e.getMessage() == null) {
                errorResponse.put("message", "空指针异常：周榜数据为空");
            } else {
                errorResponse.put("message", "空指针异常：" + e.getMessage());
            }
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
     * 获取月榜
     * GET http://localhost:8080/api/rank/monthly
     */
    @GetMapping("/monthly")
    public ResponseEntity<Map<String, Object>> getMonthlyRank(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            if (page < 1) {
                page = 1;
            }
            if (size < 1 || size > 100) {
                size = 20;
            }

            Map<String, Object> rankData = rankService.getMonthlyRank(page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取月排名成功");
            response.put("data", rankData);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            if (e.getMessage() == null) {
                errorResponse.put("message", "空指针异常：月榜数据为空");
            } else {
                errorResponse.put("message", "空指针异常：" + e.getMessage());
            }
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
     * 获取我的排名
     * GET http://localhost:8080/api/rank/my
     * 支持两种方式：1. 请求参数传userId 2. 从Token自动提取
     */
    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> getMyRank(
            @RequestParam(required = false) Long userId,
            HttpServletRequest request) {
        try {
            // 优先使用请求参数的userId，否则从Token提取
            if (userId == null) {
                userId = getUserIdFromToken(request);
            }
            if (userId == null) {
                throw new RuntimeException("用户ID不能为空（请通过参数或Token传递）");
            }

            Map<String, Object> myRank = rankService.getMyRank(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取我的排名成功");
            response.put("data", myRank);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            if (e.getMessage() == null) {
                errorResponse.put("message", "空指针异常：我的排名数据为空");
            } else {
                errorResponse.put("message", "空指针异常：" + e.getMessage());
            }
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
     * 获取学院排行榜
     * GET http://localhost:8080/api/rank/college
     */
    @GetMapping("/college")
    public ResponseEntity<Map<String, Object>> getCollegeRank() {
        try {
            Map<String, Object> collegeRank = rankService.getCollegeRank();

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "获取学院排名成功");
            response.put("data", collegeRank);

            return ResponseEntity.ok(response);
        } catch (NullPointerException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            if (e.getMessage() == null) {
                errorResponse.put("message", "空指针异常：学院排名数据为空");
            } else {
                errorResponse.put("message", "空指针异常：" + e.getMessage());
            }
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