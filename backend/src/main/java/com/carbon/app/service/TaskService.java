package com.carbon.app.service;

import com.carbon.app.entity.Task;
import com.carbon.app.entity.User;
import com.carbon.app.entity.UserTask;
import com.carbon.app.repository.TaskRepository;
import com.carbon.app.repository.UserTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 任务服务层：处理任务的增删改查、用户完成任务、管理员审核任务等核心逻辑
 * 已适配前端字段要求，区分管理员/普通用户数据权限
 * 修复：取消自动审核逻辑，所有任务提交后均为PENDING状态，需管理员审核
 */
@Service
public class TaskService {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserTaskRepository userTaskRepository;

    @Autowired
    private UserService userService;

    // ========== 管理员角色校验方法 ==========
    /**
     * 校验用户是否为管理员/审核员
     * @param user 当前用户
     * @throws RuntimeException 无管理员权限时抛出异常
     */
    private void checkAdminRole(User user) {
        if (user == null) {
            throw new RuntimeException("用户信息不能为空");
        }
        // 仅ADMIN角色可执行管理员操作
        if (!"ADMIN".equals(user.getRole())) {
            throw new RuntimeException("无管理员权限，禁止操作");
        }
    }

    // ========== 核心：获取所有任务并关联用户状态（适配前端字段） ==========
    /**
     * 获取所有任务并关联用户完成/审核状态（区分管理员/普通用户权限）
     * @param userId 当前用户ID
     * @return 包含任务基础信息+用户关联状态的Map列表（前端可直接解析）
     */
    public List<Map<String, Object>> getTasksWithUserStatus(Long userId) {
        // 1. 获取当前用户信息 + 判断是否为管理员
        User user = userService.getUserById(userId);
        boolean isAdmin = "ADMIN".equals(user.getRole());

        // 2. 区分权限获取任务列表：管理员看所有任务，普通用户只看活跃任务
        List<Task> allTasks = isAdmin ? taskRepository.findAll() : getAllActiveTasks();

        // 3. 区分权限获取UserTask记录：
        //    - 管理员：获取所有用户的审核记录
        //    - 普通用户：仅获取自己的审核记录
        List<UserTask> allUserTasks = isAdmin
                ? userTaskRepository.findAll()
                : userTaskRepository.findByUser(user);

        // 4. 构建 taskId -> List<UserTask> 映射（支持多用户提交同一任务）
        Map<Long, List<UserTask>> taskIdToUserTasks = new HashMap<>();
        for (UserTask ut : allUserTasks) {
            taskIdToUserTasks.computeIfAbsent(ut.getTask().getId(), k -> new ArrayList<>()).add(ut);
        }

        // 5. 组装任务信息 + 用户关联状态（完全匹配前端字段要求）
        return allTasks.stream().map(task -> {
            Map<String, Object> taskMap = new HashMap<>();

            // ---------------- 基础任务字段（与前端一一对应） ----------------
            taskMap.put("id", task.getId());                     // 任务ID
            taskMap.put("title", task.getTitle());               // 任务标题
            taskMap.put("description", task.getDescription());   // 任务描述
            taskMap.put("taskType", task.getTaskType());         // 任务类型（DAILY/WEEKLY等）
            taskMap.put("difficulty", task.getDifficulty());     // 难度（EASY/MEDIUM/HARD）
            taskMap.put("carbonPoints", task.getCarbonPoints()); // 碳积分
            taskMap.put("estimatedTime", task.getEstimatedTime()); // 预计耗时（分钟）
            taskMap.put("createdAt", task.getCreatedAt());       // 创建时间
            taskMap.put("status", task.getStatus());             // 任务本身状态（ACTIVE/INACTIVE）

            // ---------------- 用户关联的审核状态（核心字段） ----------------
            List<UserTask> userTasks = taskIdToUserTasks.getOrDefault(task.getId(), new ArrayList<>());

            if (isAdmin) {
                // 管理员：显示所有用户的待审核记录
                List<UserTask> pendingUserTasks = userTasks.stream()
                        .filter(ut -> "PENDING".equals(ut.getStatus()))
                        .collect(Collectors.toList());

                if (!pendingUserTasks.isEmpty()) {
                    // 取第一条待审核记录（可扩展为多条）
                    UserTask pendingUT = pendingUserTasks.get(0);
                    taskMap.put("userTaskStatus", pendingUT.getStatus());       // 审核状态（PENDING）
                    taskMap.put("userTaskId", pendingUT.getId());               // 审核记录ID（用于审核操作）
                    taskMap.put("userId", pendingUT.getUser().getId());         // 提交人ID
                    taskMap.put("userName", pendingUT.getUser().getUsername()); // 提交人名称（前端显示）
                    taskMap.put("proofImage", pendingUT.getProofImage());       // 凭证图片URL
                } else {
                    // 无待审核记录
                    taskMap.put("userTaskStatus", "NONE");
                    taskMap.put("userTaskId", null);
                    taskMap.put("userId", null);
                    taskMap.put("userName", null);
                    taskMap.put("proofImage", null);
                }
            } else {
                // 普通用户：仅显示自己的任务状态
                if (!userTasks.isEmpty()) {
                    UserTask userTask = userTasks.get(0);
                    taskMap.put("userTaskStatus", userTask.getStatus());       // 自己的任务状态（NONE/PENDING/COMPLETED/REJECTED）
                    taskMap.put("userTaskId", userTask.getId());               // 自己的审核记录ID
                    taskMap.put("userId", userId);                             // 自己的用户ID（前端过滤用）
                    taskMap.put("userName", user.getUsername());               // 自己的用户名
                    taskMap.put("proofImage", userTask.getProofImage());       // 自己上传的凭证图片
                } else {
                    // 未完成该任务
                    taskMap.put("userTaskStatus", "NONE");
                    taskMap.put("userTaskId", null);
                    taskMap.put("userId", userId);
                    taskMap.put("userName", user.getUsername());
                    taskMap.put("proofImage", null);
                }
            }

            return taskMap;
        }).collect(Collectors.toList());
    }

    // ========== 基础任务操作 ==========
    /**
     * 获取所有活跃任务（普通用户可见）
     * @return 活跃任务列表
     */
    public List<Task> getAllActiveTasks() {
        return taskRepository.findByStatus("ACTIVE");
    }

    /**
     * 根据ID获取任务详情
     * @param taskId 任务ID
     * @return 任务实体
     * @throws RuntimeException 任务不存在时抛出异常
     */
    public Task getTaskById(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
    }

    // ========== 管理员操作：创建/更新/删除任务 ==========
    /**
     * 创建任务（仅管理员可操作）
     * @param task 任务信息
     * @param adminId 管理员ID
     * @return 创建后的任务实体
     * @throws RuntimeException 校验失败时抛出异常
     */
    @Transactional
    public Task createTask(Task task, Long adminId) {
        // 1. 校验管理员权限
        User admin = userService.getUserById(adminId);
        checkAdminRole(admin);

        // 2. 业务参数校验
        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            throw new RuntimeException("任务标题不能为空");
        }
        if (task.getCarbonPoints() == null || task.getCarbonPoints().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("碳积分必须大于0");
        }

        // 3. 设置默认状态并保存
        task.setStatus("ACTIVE");
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        return taskRepository.save(task);
    }

    /**
     * 更新任务（仅管理员可操作）
     * @param taskId 任务ID
     * @param taskDetails 待更新的任务信息
     * @param adminId 管理员ID
     * @return 更新后的任务实体
     */
    @Transactional
    public Task updateTask(Long taskId, Task taskDetails, Long adminId) {
        // 1. 校验管理员权限
        User admin = userService.getUserById(adminId);
        checkAdminRole(admin);

        // 2. 查询原任务
        Task task = getTaskById(taskId);

        // 3. 更新字段（非空才更新）
        if (taskDetails.getTitle() != null) {
            task.setTitle(taskDetails.getTitle());
        }
        if (taskDetails.getDescription() != null) {
            task.setDescription(taskDetails.getDescription());
        }
        if (taskDetails.getTaskType() != null) {
            task.setTaskType(taskDetails.getTaskType());
        }
        if (taskDetails.getCarbonPoints() != null) {
            task.setCarbonPoints(taskDetails.getCarbonPoints());
        }
        if (taskDetails.getDifficulty() != null) {
            task.setDifficulty(taskDetails.getDifficulty());
        }
        if (taskDetails.getEstimatedTime() != null) {
            task.setEstimatedTime(taskDetails.getEstimatedTime());
        }
        if (taskDetails.getMaxCompletions() != null) {
            task.setMaxCompletions(taskDetails.getMaxCompletions());
        }

        // 4. 更新时间并保存
        task.setUpdatedAt(LocalDateTime.now());
        return taskRepository.save(task);
    }

    /**
     * 删除任务（逻辑删除，仅管理员可操作）
     * @param taskId 任务ID
     * @param adminId 管理员ID
     */
    @Transactional
    public void deleteTask(Long taskId, Long adminId) {
        // 1. 校验管理员权限
        User admin = userService.getUserById(adminId);
        checkAdminRole(admin);

        // 2. 查询原任务并设置为非活跃
        Task task = getTaskById(taskId);
        task.setStatus("INACTIVE");
        task.setUpdatedAt(LocalDateTime.now());
        taskRepository.save(task);
    }

    // ========== 普通用户操作：完成任务 ==========
    /**
     * 用户完成单个任务（支持上传凭证）
     * @param userId 用户ID
     * @param taskId 任务ID
     * @param proofImage 凭证图片URL
     * @return 完成结果（包含任务、用户、审核记录信息）
     * 修复：取消自动审核逻辑，所有任务提交后均为PENDING状态
     */
    @Transactional
    public Map<String, Object> completeTask(Long userId, Long taskId, String proofImage) {
        User user = userService.getUserById(userId);
        Task task = getTaskById(taskId);

        // 1. 检查任务是否活跃
        if (!"ACTIVE".equals(task.getStatus())) {
            throw new RuntimeException("该任务当前不可用");
        }

        // 2. 检查用户今日是否已完成/审核中该任务
        Optional<UserTask> existingTask = userTaskRepository.findUserTaskByUserAndTaskAndDate(
                user, task, LocalDate.now()
        );
        if (existingTask.isPresent()) {
            UserTask userTask = existingTask.get();
            if ("COMPLETED".equals(userTask.getStatus())) {
                throw new RuntimeException("今天已经完成过这个任务了");
            } else if ("PENDING".equals(userTask.getStatus())) {
                throw new RuntimeException("这个任务正在审核中，请耐心等待");
            }
        }

        // 3. 创建用户任务审核记录（所有任务均为PENDING状态）
        UserTask userTask = new UserTask(user, task);
        userTask.setProofImage(proofImage);
        userTask.setStatus("PENDING");  // 核心：所有任务默认待审核，无自动审核
        userTask.setCompletedAt(LocalDateTime.now());

        // 4. 保存审核记录
        userTaskRepository.save(userTask);

        // 5. 组装返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("userTask", userTask);
        result.put("task", task);
        result.put("user", user);
        return result;
    }

    /**
     * 批量完成任务（支持上传凭证）
     * @param userId 用户ID
     * @param taskIds 任务ID列表
     * @param proofImage 凭证图片URL
     * @return 批量完成结果（成功/失败任务列表）
     */
    @Transactional
    public Map<String, Object> completeTasksBatch(Long userId, List<Long> taskIds, String proofImage) {
        User user = userService.getUserById(userId);
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> completedTasks = new ArrayList<>();
        List<Map<String, Object>> failedTasks = new ArrayList<>();

        // 遍历任务ID，逐个完成
        for (Long taskId : taskIds) {
            try {
                Map<String, Object> taskResult = completeTask(userId, taskId, proofImage);
                completedTasks.add(taskResult);
            } catch (RuntimeException e) {
                failedTasks.add(Map.of(
                        "taskId", taskId,
                        "error", e.getMessage()
                ));
            }
        }

        // 组装批量结果
        result.put("completedTasks", completedTasks);
        result.put("failedTasks", failedTasks);
        result.put("totalCount", taskIds.size());
        result.put("successCount", completedTasks.size());
        result.put("failCount", failedTasks.size());
        return result;
    }

    // ========== 普通用户操作：查询任务完成状态 ==========
    /**
     * 获取用户的任务完成统计信息
     * @param userId 用户ID
     * @return 完成统计（今日/累计积分、已完成/待审核任务数等）
     */
    public Map<String, Object> getUserTaskStatus(Long userId) {
        User user = userService.getUserById(userId);

        // 1. 查询用户的各类任务记录
        List<UserTask> completedTasks = userTaskRepository.findByUserAndStatus(user, "COMPLETED");
        List<UserTask> pendingTasks = userTaskRepository.findByUserAndStatus(user, "PENDING");
        List<UserTask> todayTasks = userTaskRepository.findUserTasksByUserAndDate(user, LocalDate.now());

        // 2. 计算今日/累计积分
        BigDecimal todayPoints = todayTasks.stream()
                .filter(ut -> "COMPLETED".equals(ut.getStatus()))
                .map(ut -> ut.getTask().getCarbonPoints())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalPoints = completedTasks.stream()
                .map(ut -> ut.getTask().getCarbonPoints())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        // 3. 组装统计结果
        Map<String, Object> result = new HashMap<>();
        result.put("totalCompleted", completedTasks.size());
        result.put("pendingTasks", pendingTasks.size());
        result.put("todayCompleted", todayTasks.stream()
                .filter(ut -> "COMPLETED".equals(ut.getStatus())).count());
        result.put("todayPoints", todayPoints);
        result.put("totalPoints", totalPoints);
        result.put("completedTasks", completedTasks);
        result.put("pendingTasksList", pendingTasks);

        return result;
    }

    // ========== 管理员操作：审核任务 ==========
    /**
     * 获取所有待审核任务（仅管理员可看）
     * @param adminId 管理员ID
     * @return 待审核任务列表（包含提交人、凭证图片等信息）
     */
    public List<Map<String, Object>> getPendingTasks(Long adminId) {
        // 1. 校验管理员权限
        User admin = userService.getUserById(adminId);
        checkAdminRole(admin);

        // 2. 查询所有待审核记录
        List<UserTask> pendingTasks = userTaskRepository.findAll().stream()
                .filter(ut -> "PENDING".equals(ut.getStatus()))
                .collect(Collectors.toList());

        // 3. 组装前端需要的格式
        return pendingTasks.stream().map(ut -> {
            Map<String, Object> taskInfo = new HashMap<>();
            taskInfo.put("id", ut.getId());
            taskInfo.put("user", Map.of(
                    "id", ut.getUser().getId(),
                    "username", ut.getUser().getUsername(),
                    "studentId", ut.getUser().getStudentId()
            ));
            taskInfo.put("task", Map.of(
                    "id", ut.getTask().getId(),
                    "title", ut.getTask().getTitle(),
                    "carbonPoints", ut.getTask().getCarbonPoints()
            ));
            taskInfo.put("proofImage", ut.getProofImage());
            taskInfo.put("completedAt", ut.getCompletedAt());
            return taskInfo;
        }).collect(Collectors.toList());
    }

    /**
     * 审核用户提交的任务（仅管理员可操作）
     * @param adminId 管理员ID
     * @param userTaskId 审核记录ID
     * @param approved 是否通过
     * @param remark 审核备注
     * @return 审核结果
     */
    @Transactional
    public Map<String, Object> reviewTask(Long adminId, Long userTaskId, boolean approved, String remark) {
        // 1. 校验管理员权限
        User admin = userService.getUserById(adminId);
        checkAdminRole(admin);

        // 2. 查询审核记录
        UserTask userTask = userTaskRepository.findById(userTaskId)
                .orElseThrow(() -> new RuntimeException("任务记录不存在"));

        // 3. 检查审核状态（仅待审核任务可操作）
        if (!"PENDING".equals(userTask.getStatus())) {
            throw new RuntimeException("该任务不需要审核（当前状态：" + userTask.getStatus() + "）");
        }

        // 4. 执行审核逻辑
        if (approved) {
            // 审核通过：更新状态 + 增加用户积分
            userTask.setStatus("COMPLETED");
            userTask.setAdminRemark(remark);

            User user = userTask.getUser();
            Task task = userTask.getTask();
            BigDecimal newCarbonPoints = user.getCarbonPoints().add(task.getCarbonPoints());
            BigDecimal newTotalReduction = user.getTotalCarbonReduction().add(task.getCarbonPoints());

            user.setCarbonPoints(newCarbonPoints);
            user.setTotalCarbonReduction(newTotalReduction);
            userService.updateUser(user);
        } else {
            // 审核拒绝：仅更新状态和备注
            userTask.setStatus("REJECTED");
            userTask.setAdminRemark(remark);
        }

        // 5. 保存审核结果
        userTaskRepository.save(userTask);

        // 6. 组装返回结果
        return Map.of(
                "userTask", userTask,
                "user", userTask.getUser(),
                "task", userTask.getTask(),
                "approved", approved,
                "adminRemark", remark
        );
    }

    // ========== 补充：获取推荐任务（兼容Controller调用） ==========
    /**
     * 获取推荐任务（默认返回所有活跃任务，按创建时间倒序）
     * @param userId 用户ID（暂未使用，预留扩展）
     * @return 推荐任务列表
     */
    public List<Task> getRecommendedTasks(Long userId) {
        return taskRepository.findByStatusOrderByCreatedAtDesc("ACTIVE");
    }
}