package com.carbon.app.controller;

import com.carbon.app.entity.User;
import com.carbon.app.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
// 移除 @RequiredArgsConstructor，使用显式构造函数
public class UserController {

    private final UserService userService;

    // 使用构造函数注入
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 用户注册接口
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        try {
            Map<String, Object> result = userService.register(user);
            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "注册成功");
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
     * 用户登录接口
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> loginData) {
        try {
            String studentId = loginData.get("studentId");
            String password = loginData.get("password");

            if (studentId == null || password == null || studentId.isBlank() || password.isBlank()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("code", 400);
                errorResponse.put("message", "学号和密码不能为空");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Map<String, Object> result = userService.login(studentId, password);
            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("message", "登录成功");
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
     * 获取用户信息接口
     */
    @GetMapping("/info/{id}")
    public ResponseEntity<?> getUserInfo(@PathVariable Long id) {
        try {
            User user = userService.getUserById(id);
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.getId());
            userInfo.put("studentId", user.getStudentId());
            userInfo.put("username", user.getUsername());
            userInfo.put("avatar", user.getAvatar());
            userInfo.put("college", user.getCollege());
            userInfo.put("grade", user.getGrade());
            userInfo.put("carbonPoints", user.getCarbonPoints());
            userInfo.put("totalCarbonReduction", user.getTotalCarbonReduction());
            userInfo.put("createdAt", user.getCreatedAt());

            Map<String, Object> response = new HashMap<>();
            response.put("code", 200);
            response.put("data", userInfo);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}