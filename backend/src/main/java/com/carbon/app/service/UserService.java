package com.carbon.app.service;

import com.carbon.app.entity.User;
import com.carbon.app.repository.UserRepository;
import com.carbon.app.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /**
     * 用户注册
     */
    public Map<String, Object> register(User user) {
        // 1. 校验入参（避免空指针）
        if (user == null || user.getStudentId() == null || user.getPassword() == null) {
            throw new RuntimeException("学号/密码不能为空");
        }

        // 2. 检查学号是否已存在
        if (userRepository.existsByStudentId(user.getStudentId())) {
            throw new RuntimeException("学号已注册");
        }

        // 3. 加密密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // 4. 设置默认值（修复：BigDecimal 类型赋值）
        if (user.getCarbonPoints() == null) {
            user.setCarbonPoints(BigDecimal.ZERO); // 替换 0.0 为 BigDecimal.ZERO
        }
        if (user.getTotalCarbonReduction() == null) {
            user.setTotalCarbonReduction(BigDecimal.ZERO); // 替换 0.0 为 BigDecimal.ZERO
        }
        // 新增：注册时默认角色为USER
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("USER");
        }
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        // 5. 保存用户
        User savedUser = userRepository.save(user);

        // 6. 返回结果（隐藏密码）
        Map<String, Object> result = new HashMap<>();
        result.put("id", savedUser.getId());
        result.put("studentId", savedUser.getStudentId());
        result.put("username", savedUser.getUsername());
        result.put("college", savedUser.getCollege());
        result.put("grade", savedUser.getGrade());
        result.put("carbonPoints", savedUser.getCarbonPoints());
        result.put("totalCarbonReduction", savedUser.getTotalCarbonReduction());

        return result;
    }

    /**
     * 用户登录
     */
    public Map<String, Object> login(String studentId, String password) {
        // 1. 校验入参
        if (studentId == null || studentId.isBlank() || password == null || password.isBlank()) {
            throw new RuntimeException("学号和密码不能为空");
        }

        // 2. 根据学号查找用户
        User user = userRepository.findByStudentId(studentId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // 3. 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        // 4. 生成带角色的JWT Token（核心修改）
        Double carbonPointsDouble = user.getCarbonPoints() != null ? user.getCarbonPoints().doubleValue() : 0.0;
        String token = jwtUtil.generateToken(
                user.getId(),
                user.getStudentId(),
                user.getUsername(),
                carbonPointsDouble,
                user.getRole() // 新增：传入用户角色
        );

        // 5. 返回用户信息和token（新增role字段）
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("studentId", user.getStudentId());
        userInfo.put("username", user.getUsername());
        userInfo.put("avatar", user.getAvatar());
        userInfo.put("college", user.getCollege());
        userInfo.put("grade", user.getGrade());
        userInfo.put("role", user.getRole()); // 新增：返回角色给前端
        userInfo.put("carbonPoints", user.getCarbonPoints());
        userInfo.put("totalCarbonReduction", user.getTotalCarbonReduction());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", userInfo);

        return result;
    }

    /**
     * 根据ID获取用户信息
     */
    public User getUserById(Long id) {
        if (id == null || id <= 0) {
            throw new RuntimeException("用户ID不合法");
        }
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
    }

    /**
     * 更新用户信息（核心：适配lombok的User实体）
     */
    public User updateUser(User user) {
        // 1. 校验用户ID
        if (user.getId() == null || user.getId() <= 0) {
            throw new RuntimeException("用户ID不合法");
        }

        // 2. 查询数据库中的原用户
        User existingUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // 3. 更新可修改字段（仅更新非null值，保留原有数据）
        if (user.getUsername() != null) {
            existingUser.setUsername(user.getUsername());
        }
        if (user.getAvatar() != null) {
            existingUser.setAvatar(user.getAvatar());
        }
        if (user.getCollege() != null) {
            existingUser.setCollege(user.getCollege());
        }
        if (user.getGrade() != null) {
            existingUser.setGrade(user.getGrade());
        }
        // 重点：更新碳积分（TaskService核心调用，已适配 BigDecimal）
        if (user.getCarbonPoints() != null) {
            existingUser.setCarbonPoints(user.getCarbonPoints());
        }
        if (user.getTotalCarbonReduction() != null) {
            existingUser.setTotalCarbonReduction(user.getTotalCarbonReduction());
        }

        // 4. 更新时间戳
        existingUser.setUpdatedAt(LocalDateTime.now());

        // 5. 保存并返回更新后的用户
        return userRepository.save(existingUser);
    }
}