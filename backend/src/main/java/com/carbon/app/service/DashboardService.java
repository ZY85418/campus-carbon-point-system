package com.carbon.app.service;

import com.carbon.app.entity.Task;
import com.carbon.app.entity.User;
import com.carbon.app.entity.UserTask;
import com.carbon.app.repository.TaskRepository;
import com.carbon.app.repository.UserRepository;
import com.carbon.app.repository.UserTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private UserService userService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserTaskRepository userTaskRepository;

    // 获取首页数据（全量空值防护 + 前置校验）
    public Map<String, Object> getHomeData(Long userId) {
        // 1. 前置校验：userId非空
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        // 2. 获取用户并校验非空
        User user = userService.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在（ID：" + userId + "）");
        }

        Map<String, Object> homeData = new HashMap<>();

        // 3. 用户基本信息（所有字段空值兜底）
        homeData.put("user", Map.of(
                "id", user.getId() != null ? user.getId() : 0L,
                "username", user.getUsername() != null ? user.getUsername() : "",
                "avatar", user.getAvatar() != null ? user.getAvatar() : "",
                "carbonPoints", user.getCarbonPoints() != null ? user.getCarbonPoints() : BigDecimal.ZERO,
                "totalCarbonReduction", user.getTotalCarbonReduction() != null ? user.getTotalCarbonReduction() : BigDecimal.ZERO,
                "rank", calculateUserRank(userId)
        ));

        // 4. 今日数据
        homeData.put("today", getTodayData(userId));

        // 5. 本周数据
        homeData.put("week", getWeekData(userId));

        // 6. 推荐任务（最多3个，非空校验）
        List<Task> recommendedTasks = taskService.getRecommendedTasks(userId);
        recommendedTasks = recommendedTasks == null ? new ArrayList<>() : recommendedTasks;
        homeData.put("recommendedTasks", recommendedTasks.stream()
                .limit(3)
                .collect(Collectors.toList()));

        // 7. 活跃任务统计（非空+字段校验）
        List<Task> activeTasks = taskService.getAllActiveTasks();
        activeTasks = activeTasks == null ? new ArrayList<>() : activeTasks;
        homeData.put("taskStats", Map.of(
                "totalTasks", activeTasks.size(),
                "dailyTasks", activeTasks.stream()
                        .filter(t -> t != null && "DAILY".equals(t.getTaskType()))
                        .count(),
                "challengeTasks", activeTasks.stream()
                        .filter(t -> t != null && "CHALLENGE".equals(t.getTaskType()))
                        .count()
        ));

        // 8. 成就徽章
        homeData.put("badges", getUserBadges(userId));

        return homeData;
    }

    // 获取今日数据（完整空值防护）
    public Map<String, Object> getTodayData(Long userId) {
        // 前置校验
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        User user = userService.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在（ID：" + userId + "）");
        }

        LocalDate today = LocalDate.now();

        // 今日完成的任务（非空校验）
        List<UserTask> todayTasks = userTaskRepository.findUserTasksByUserAndDate(user, today);
        todayTasks = todayTasks == null ? new ArrayList<>() : todayTasks;

        long completedCount = todayTasks.stream()
                .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()))
                .count();

        // BigDecimal 累加 + 全量空值防护
        BigDecimal todayPoints = todayTasks.stream()
                .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()))
                .map(ut -> {
                    if (ut == null || ut.getTask() == null) {
                        return BigDecimal.ZERO;
                    }
                    return ut.getTask().getCarbonPoints() != null ? ut.getTask().getCarbonPoints() : BigDecimal.ZERO;
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        // 今日可做任务（非空校验）
        List<Task> activeTasks = taskService.getAllActiveTasks();
        activeTasks = activeTasks == null ? new ArrayList<>() : activeTasks;

        Set<Long> completedTaskIds = todayTasks.stream()
                .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()) && ut.getTask() != null)
                .map(ut -> ut.getTask().getId())
                .collect(Collectors.toSet());

        List<Task> availableTasks = activeTasks.stream()
                .filter(task -> task != null && !completedTaskIds.contains(task.getId()))
                .collect(Collectors.toList());

        return Map.of(
                "date", today.toString(),
                "completedCount", completedCount,
                "todayPoints", todayPoints,
                "availableTasks", availableTasks.size(),
                "streakDays", calculateStreakDays(userId)
        );
    }

    // 获取本周数据（完整空值防护）
    public Map<String, Object> getWeekData(Long userId) {
        // 前置校验
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        User user = userService.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在（ID：" + userId + "）");
        }

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(today.getDayOfWeek().getValue() - 1);

        Map<String, Object> weekData = new HashMap<>();
        weekData.put("weekStart", weekStart.toString());
        weekData.put("weekEnd", today.toString());

        // 计算本周每天的数据
        List<Map<String, Object>> dailyData = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            List<UserTask> dayTasks = userTaskRepository.findUserTasksByUserAndDate(user, date);
            dayTasks = dayTasks == null ? new ArrayList<>() : dayTasks;

            // BigDecimal 累加 + 全量空值防护
            BigDecimal dayPoints = dayTasks.stream()
                    .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()))
                    .map(ut -> {
                        if (ut == null || ut.getTask() == null) {
                            return BigDecimal.ZERO;
                        }
                        return ut.getTask().getCarbonPoints() != null ? ut.getTask().getCarbonPoints() : BigDecimal.ZERO;
                    })
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);

            dailyData.add(Map.of(
                    "date", date.toString(),
                    "points", dayPoints,
                    "taskCount", dayTasks.size()
            ));
        }

        weekData.put("dailyData", dailyData);

        // 本周总计
        BigDecimal weekTotalPoints = dailyData.stream()
                .map(day -> (BigDecimal) day.get("points"))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        weekData.put("weekTotalPoints", weekTotalPoints);
        weekData.put("weekTaskCount", dailyData.stream()
                .mapToInt(day -> (Integer) day.get("taskCount"))
                .sum());

        return weekData;
    }

    // 获取用户统计（完整空值防护）
    public Map<String, Object> getUserStats(Long userId) {
        // 前置校验
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        User user = userService.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在（ID：" + userId + "）");
        }

        // 所有用户任务（非空校验）
        List<UserTask> allUserTasks = userTaskRepository.findByUser(user);
        allUserTasks = allUserTasks == null ? new ArrayList<>() : allUserTasks;

        List<UserTask> completedTasks = allUserTasks.stream()
                .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()))
                .collect(Collectors.toList());

        // 按任务类型统计（非空校验）
        Map<String, Long> taskTypeStats = completedTasks.stream()
                .filter(ut -> ut != null && ut.getTask() != null && ut.getTask().getTaskType() != null)
                .collect(Collectors.groupingBy(
                        ut -> ut.getTask().getTaskType(),
                        Collectors.counting()
                ));

        // 按难度统计（非空校验）
        Map<String, Long> difficultyStats = completedTasks.stream()
                .filter(ut -> ut != null && ut.getTask() != null && ut.getTask().getDifficulty() != null)
                .collect(Collectors.groupingBy(
                        ut -> ut.getTask().getDifficulty(),
                        Collectors.counting()
                ));

        // 计算平均每日积分
        long daysSinceJoin = ChronoUnit.DAYS.between(
                user.getCreatedAt() != null ? user.getCreatedAt().toLocalDate() : LocalDate.now(),
                LocalDate.now()
        );
        daysSinceJoin = Math.max(daysSinceJoin, 1);

        // 空值防护：确保 totalCarbonReduction 非NULL
        BigDecimal totalReduction = user.getTotalCarbonReduction() != null ? user.getTotalCarbonReduction() : BigDecimal.ZERO;
        BigDecimal avgDailyPoints = totalReduction
                .divide(BigDecimal.valueOf(daysSinceJoin), 2, RoundingMode.HALF_UP);

        // 计算完成率
        double completionRate = calculateCompletionRate(userId);

        return Map.of(
                "totalTasksCompleted", completedTasks.size(),
                "totalCarbonPoints", user.getCarbonPoints() != null ? user.getCarbonPoints() : BigDecimal.ZERO,
                "totalCarbonReduction", totalReduction,
                "daysSinceJoin", daysSinceJoin,
                "avgDailyPoints", avgDailyPoints,
                "taskTypeStats", taskTypeStats,
                "difficultyStats", difficultyStats,
                "completionRate", completionRate
        );
    }

    // 计算连续签到/完成任务天数
    private int calculateStreakDays(Long userId) {
        // 前置校验
        if (userId == null) {
            return 0;
        }
        User user = userService.getUserById(userId);
        if (user == null) {
            return 0;
        }

        LocalDate today = LocalDate.now();
        int streak = 0;

        // 检查最近7天是否有连续完成任务
        for (int i = 0; i < 7; i++) {
            LocalDate date = today.minusDays(i);
            List<UserTask> dayTasks = userTaskRepository.findUserTasksByUserAndDate(user, date);
            dayTasks = dayTasks == null ? new ArrayList<>() : dayTasks;

            boolean hasCompleted = dayTasks.stream()
                    .anyMatch(ut -> ut != null && "COMPLETED".equals(ut.getStatus()));

            if (hasCompleted) {
                streak++;
            } else {
                break;
            }
        }

        return streak;
    }

    // 计算用户排名（终极防护：杜绝所有空指针）
    private int calculateUserRank(Long userId) {
        // 1. 前置校验
        if (userId == null) {
            return 0;
        }

        // 2. 获取所有用户并校验
        List<User> allUsers = userRepository.findAll();
        if (allUsers == null || allUsers.isEmpty()) {
            return 1; // 无其他用户时排名为1
        }

        // 3. 安全过滤：移除null用户 + 初始化null字段
        List<User> safeUsers = new ArrayList<>();
        for (User u : allUsers) {
            if (u == null) {
                continue;
            }
            // 强制初始化核心字段
            if (u.getId() == null) {
                u.setId(0L);
            }
            if (u.getTotalCarbonReduction() == null) {
                u.setTotalCarbonReduction(BigDecimal.ZERO);
            }
            safeUsers.add(u);
        }

        // 4. 排序（绝对无空指针）
        safeUsers.sort((u1, u2) -> {
            BigDecimal u1Value = u1.getTotalCarbonReduction();
            BigDecimal u2Value = u2.getTotalCarbonReduction();
            return u2Value.compareTo(u1Value); // 降序排序
        });

        // 5. 查找当前用户的排名
        int rank = 1;
        for (int i = 0; i < safeUsers.size(); i++) {
            User u = safeUsers.get(i);
            if (u.getId().equals(userId)) {
                rank = i + 1;
                break;
            }
        }

        return rank;
    }

    // 计算任务完成率
    private double calculateCompletionRate(Long userId) {
        // 前置校验
        if (userId == null) {
            return 0.0;
        }
        User user = userService.getUserById(userId);
        if (user == null) {
            return 0.0;
        }

        List<UserTask> allUserTasks = userTaskRepository.findByUser(user);
        allUserTasks = allUserTasks == null ? new ArrayList<>() : allUserTasks;

        long totalAttempts = allUserTasks.size();
        if (totalAttempts == 0) {
            return 0.0;
        }

        long completedCount = allUserTasks.stream()
                .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()))
                .count();

        // 计算完成率（保留2位小数）
        return BigDecimal.valueOf(completedCount)
                .divide(BigDecimal.valueOf(totalAttempts), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
    }

    // 获取用户徽章（完整空值防护）
    private List<Map<String, Object>> getUserBadges(Long userId) {
        // 前置校验
        if (userId == null) {
            return new ArrayList<>();
        }
        User user = userService.getUserById(userId);
        if (user == null) {
            return new ArrayList<>();
        }

        List<Map<String, Object>> badges = new ArrayList<>();

        // 空值防护：确保totalCarbonReduction非NULL
        BigDecimal totalReduction = user.getTotalCarbonReduction() != null ? user.getTotalCarbonReduction() : BigDecimal.ZERO;

        // 碳减排先锋（>= 100kg）
        if (totalReduction.compareTo(BigDecimal.valueOf(100)) >= 0) {
            badges.add(Map.of(
                    "name", "碳减排先锋",
                    "icon", "🏆",
                    "description", "累计减排超过100kg CO₂"
            ));
        }

        // 环保大使（>= 500kg）
        if (totalReduction.compareTo(BigDecimal.valueOf(500)) >= 0) {
            badges.add(Map.of(
                    "name", "环保大使",
                    "icon", "🌟",
                    "description", "累计减排超过500kg CO₂"
            ));
        }

        // 坚持之星（连续7天）
        int streakDays = calculateStreakDays(userId);
        if (streakDays >= 7) {
            badges.add(Map.of(
                    "name", "坚持之星",
                    "icon", "🔥",
                    "description", "连续7天完成任务"
            ));
        }

        // 任务达人（完成10个以上）
        List<UserTask> completedTasks = userTaskRepository.findByUser(user);
        completedTasks = completedTasks == null ? new ArrayList<>() : completedTasks;
        completedTasks = completedTasks.stream()
                .filter(ut -> ut != null && "COMPLETED".equals(ut.getStatus()))
                .collect(Collectors.toList());

        if (completedTasks.size() >= 10) {
            badges.add(Map.of(
                    "name", "任务达人",
                    "icon", "✅",
                    "description", "完成10个以上任务"
            ));
        }

        return badges;
    }
}