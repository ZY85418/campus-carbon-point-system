package com.carbon.app.service;

import com.carbon.app.entity.User;
import com.carbon.app.entity.UserTask;
import com.carbon.app.repository.UserRepository;
import com.carbon.app.repository.UserTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RankService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserTaskRepository userTaskRepository;

    @Autowired
    private UserService userService;

    // 获取总排行榜（按总碳减排量）- 修复空指针 + 类型兼容
    public Map<String, Object> getTotalRank(int page, int size) {
        List<User> allUsers = userRepository.findAll();

        // 空值防护：过滤null用户 + 初始化null字段
        List<User> safeUsers = new ArrayList<>();
        for (User u : allUsers) {
            if (u == null) {
                continue;
            }
            // 强制初始化核心字段
            if (u.getTotalCarbonReduction() == null) {
                u.setTotalCarbonReduction(BigDecimal.ZERO);
            }
            if (u.getId() == null) {
                u.setId(0L);
            }
            if (u.getUsername() == null) {
                u.setUsername("未知用户");
            }
            if (u.getCollege() == null) {
                u.setCollege("未知学院");
            }
            safeUsers.add(u);
        }

        // 按总碳减排量降序排序（绝对无空指针）
        List<Map<String, Object>> rankedUsers = safeUsers.stream()
                .sorted((u1, u2) -> {
                    BigDecimal u1Val = u1.getTotalCarbonReduction();
                    BigDecimal u2Val = u2.getTotalCarbonReduction();
                    return u2Val.compareTo(u1Val);
                })
                .map(user -> createRankUserInfo(user, "total"))
                .collect(Collectors.toList());

        return createRankResponse(rankedUsers, page, size);
    }

    // 获取周榜（按本周获得的积分）- 修复空指针 + 类型兼容
    public Map<String, Object> getWeeklyRank(int page, int size) {
        LocalDate now = LocalDate.now();
        LocalDate weekStart = now.minusDays(now.getDayOfWeek().getValue() - 1);

        List<User> allUsers = userRepository.findAll();
        List<User> safeUsers = new ArrayList<>();

        // 空值防护
        for (User u : allUsers) {
            if (u == null) {
                continue;
            }
            if (u.getId() == null) {
                u.setId(0L);
            }
            safeUsers.add(u);
        }

        // 计算每个用户本周获得的积分（BigDecimal）
        List<Map<String, Object>> rankedUsers = safeUsers.stream()
                .map(user -> {
                    BigDecimal weekPoints = calculateWeekPoints(user, weekStart);
                    return createRankUserInfo(user, "weekly", weekPoints);
                })
                .sorted((u1, u2) -> {
                    // 空值防护：确保points不为null
                    BigDecimal p1 = (BigDecimal) Optional.ofNullable(u1.get("points")).orElse(BigDecimal.ZERO);
                    BigDecimal p2 = (BigDecimal) Optional.ofNullable(u2.get("points")).orElse(BigDecimal.ZERO);
                    return p2.compareTo(p1);
                })
                .collect(Collectors.toList());

        return createRankResponse(rankedUsers, page, size);
    }

    // 获取月榜（按本月获得的积分）- 修复空指针 + 类型兼容
    public Map<String, Object> getMonthlyRank(int page, int size) {
        YearMonth currentMonth = YearMonth.now();
        LocalDate monthStart = currentMonth.atDay(1);

        List<User> allUsers = userRepository.findAll();
        List<User> safeUsers = new ArrayList<>();

        // 空值防护
        for (User u : allUsers) {
            if (u == null) {
                continue;
            }
            if (u.getId() == null) {
                u.setId(0L);
            }
            safeUsers.add(u);
        }

        // 计算每个用户本月获得的积分（BigDecimal）
        List<Map<String, Object>> rankedUsers = safeUsers.stream()
                .map(user -> {
                    BigDecimal monthPoints = calculateMonthPoints(user, currentMonth);
                    return createRankUserInfo(user, "monthly", monthPoints);
                })
                .sorted((u1, u2) -> {
                    // 空值防护：确保points不为null
                    BigDecimal p1 = (BigDecimal) Optional.ofNullable(u1.get("points")).orElse(BigDecimal.ZERO);
                    BigDecimal p2 = (BigDecimal) Optional.ofNullable(u2.get("points")).orElse(BigDecimal.ZERO);
                    return p2.compareTo(p1);
                })
                .collect(Collectors.toList());

        return createRankResponse(rankedUsers, page, size);
    }

    // 获取我的排名信息 - 修复空指针 + 类型兼容
    public Map<String, Object> getMyRank(Long userId) {
        // 空值校验
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        User user = userService.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在（ID：" + userId + "）");
        }

        // 总排名 - 空值防护
        List<User> allUsers = userRepository.findAll();
        List<User> safeTotalUsers = new ArrayList<>();
        for (User u : allUsers) {
            if (u == null) {
                continue;
            }
            if (u.getTotalCarbonReduction() == null) {
                u.setTotalCarbonReduction(BigDecimal.ZERO);
            }
            safeTotalUsers.add(u);
        }

        List<User> totalRank = safeTotalUsers.stream()
                .sorted((u1, u2) -> u2.getTotalCarbonReduction().compareTo(u1.getTotalCarbonReduction()))
                .collect(Collectors.toList());

        int totalRankPosition = getRankPosition(totalRank, userId);

        // 周排名 - 空值防护
        LocalDate now = LocalDate.now();
        LocalDate weekStart = now.minusDays(now.getDayOfWeek().getValue() - 1);
        Map<Long, BigDecimal> weekPointsMap = new HashMap<>();

        safeTotalUsers.forEach(u -> {
            weekPointsMap.put(u.getId(), calculateWeekPoints(u, weekStart));
        });

        List<Long> weeklyRank = weekPointsMap.entrySet().stream()
                .sorted((e1, e2) -> {
                    BigDecimal v1 = Optional.ofNullable(e1.getValue()).orElse(BigDecimal.ZERO);
                    BigDecimal v2 = Optional.ofNullable(e2.getValue()).orElse(BigDecimal.ZERO);
                    return v2.compareTo(v1);
                })
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        int weeklyRankPosition = 0;
        if (weeklyRank.contains(userId)) {
            weeklyRankPosition = weeklyRank.indexOf(userId) + 1;
        } else {
            weeklyRankPosition = weeklyRank.size() + 1;
        }

        // 月排名 - 空值防护
        YearMonth currentMonth = YearMonth.now();
        Map<Long, BigDecimal> monthPointsMap = new HashMap<>();

        safeTotalUsers.forEach(u -> {
            monthPointsMap.put(u.getId(), calculateMonthPoints(u, currentMonth));
        });

        List<Long> monthlyRank = monthPointsMap.entrySet().stream()
                .sorted((e1, e2) -> {
                    BigDecimal v1 = Optional.ofNullable(e1.getValue()).orElse(BigDecimal.ZERO);
                    BigDecimal v2 = Optional.ofNullable(e2.getValue()).orElse(BigDecimal.ZERO);
                    return v2.compareTo(v1);
                })
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        int monthlyRankPosition = 0;
        if (monthlyRank.contains(userId)) {
            monthlyRankPosition = monthlyRank.indexOf(userId) + 1;
        } else {
            monthlyRankPosition = monthlyRank.size() + 1;
        }

        // 修复：替换Map.of()为HashMap，解决类型兼容问题
        Map<String, Object> result = new HashMap<>();
        result.put("user", createRankUserInfo(user, "total"));

        Map<String, Object> totalRankMap = new HashMap<>();
        totalRankMap.put("position", totalRankPosition);
        totalRankMap.put("totalUsers", totalRank.size());
        totalRankMap.put("topPercentage", calculateTopPercentage(totalRankPosition, totalRank.size()));
        result.put("totalRank", totalRankMap);

        Map<String, Object> weeklyRankMap = new HashMap<>();
        weeklyRankMap.put("position", weeklyRankPosition);
        weeklyRankMap.put("points", Optional.ofNullable(weekPointsMap.get(userId)).orElse(BigDecimal.ZERO));
        weeklyRankMap.put("totalUsers", weeklyRank.size());
        result.put("weeklyRank", weeklyRankMap);

        Map<String, Object> monthlyRankMap = new HashMap<>();
        monthlyRankMap.put("position", monthlyRankPosition);
        monthlyRankMap.put("points", Optional.ofNullable(monthPointsMap.get(userId)).orElse(BigDecimal.ZERO));
        monthlyRankMap.put("totalUsers", monthlyRank.size());
        result.put("monthlyRank", monthlyRankMap);

        return result;
    }

    // 获取学院排行榜 - 修复空指针 + 类型兼容
    public Map<String, Object> getCollegeRank() {
        List<User> allUsers = userRepository.findAll();

        // 空值防护：过滤null用户 + 初始化字段
        List<User> safeUsers = new ArrayList<>();
        for (User u : allUsers) {
            if (u == null) {
                continue;
            }
            if (u.getCollege() == null || u.getCollege().trim().isEmpty()) {
                continue;
            }
            if (u.getTotalCarbonReduction() == null) {
                u.setTotalCarbonReduction(BigDecimal.ZERO);
            }
            safeUsers.add(u);
        }

        // 按学院分组并计算平均积分
        Map<String, List<User>> usersByCollege = safeUsers.stream()
                .collect(Collectors.groupingBy(User::getCollege));

        List<Map<String, Object>> collegeRank = usersByCollege.entrySet().stream()
                .map(entry -> {
                    String college = entry.getKey();
                    List<User> collegeUsers = entry.getValue();

                    // 使用BigDecimal计算总积分 - 空值防护
                    BigDecimal totalPoints = collegeUsers.stream()
                            .map(u -> Optional.ofNullable(u.getTotalCarbonReduction()).orElse(BigDecimal.ZERO))
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .setScale(2, RoundingMode.HALF_UP);

                    // 计算平均积分 - 避免除以0
                    BigDecimal avgPoints = BigDecimal.ZERO;
                    if (collegeUsers.size() > 0) {
                        avgPoints = totalPoints.divide(
                                BigDecimal.valueOf(collegeUsers.size()),
                                2,
                                RoundingMode.HALF_UP
                        );
                    }

                    int userCount = collegeUsers.size();

                    // 学院TOP3用户 - 空值防护 + 修复类型兼容
                    List<Map<String, Object>> topUsers = collegeUsers.stream()
                            .sorted((u1, u2) -> {
                                BigDecimal v1 = Optional.ofNullable(u1.getTotalCarbonReduction()).orElse(BigDecimal.ZERO);
                                BigDecimal v2 = Optional.ofNullable(u2.getTotalCarbonReduction()).orElse(BigDecimal.ZERO);
                                return v2.compareTo(v1);
                            })
                            .limit(3)
                            .map(user -> {
                                // 修复：替换Map.of()为HashMap
                                Map<String, Object> userMap = new HashMap<>();
                                userMap.put("id", Optional.ofNullable(user.getId()).orElse(0L));
                                userMap.put("username", Optional.ofNullable(user.getUsername()).orElse("未知用户"));
                                userMap.put("points", Optional.ofNullable(user.getTotalCarbonReduction()).orElse(BigDecimal.ZERO));
                                return userMap;
                            })
                            .collect(Collectors.toList());

                    // 修复：替换Map.of()为HashMap
                    Map<String, Object> collegeMap = new HashMap<>();
                    collegeMap.put("college", college);
                    collegeMap.put("totalPoints", totalPoints);
                    collegeMap.put("avgPoints", avgPoints);
                    collegeMap.put("userCount", userCount);
                    collegeMap.put("topUsers", topUsers);
                    return collegeMap;
                })
                .sorted((c1, c2) -> {
                    BigDecimal v1 = (BigDecimal) Optional.ofNullable(c1.get("avgPoints")).orElse(BigDecimal.ZERO);
                    BigDecimal v2 = (BigDecimal) Optional.ofNullable(c2.get("avgPoints")).orElse(BigDecimal.ZERO);
                    return v2.compareTo(v1);
                })
                .collect(Collectors.toList());

        // 修复：替换Map.of()为HashMap
        Map<String, Object> result = new HashMap<>();
        result.put("collegeRank", collegeRank);
        result.put("totalColleges", collegeRank.size());
        result.put("updateTime", LocalDateTime.now());
        return result;
    }

    // 计算本周获得的积分（BigDecimal版本）- 修复空指针
    private BigDecimal calculateWeekPoints(User user, LocalDate weekStart) {
        if (user == null || weekStart == null) {
            return BigDecimal.ZERO;
        }

        List<UserTask> weekTasks = userTaskRepository.findByUser(user).stream()
                .filter(ut -> ut != null)
                .filter(ut -> "COMPLETED".equals(ut.getStatus()))
                .filter(ut -> {
                    if (ut.getCompletedAt() == null) {
                        return false;
                    }
                    return !ut.getCompletedAt().toLocalDate().isBefore(weekStart);
                })
                .collect(Collectors.toList());

        return weekTasks.stream()
                .map(ut -> {
                    if (ut == null || ut.getTask() == null) {
                        return BigDecimal.ZERO;
                    }
                    return Optional.ofNullable(ut.getTask().getCarbonPoints()).orElse(BigDecimal.ZERO);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // 计算本月获得的积分（BigDecimal版本）- 修复空指针
    private BigDecimal calculateMonthPoints(User user, YearMonth month) {
        if (user == null || month == null) {
            return BigDecimal.ZERO;
        }

        LocalDate monthStart = month.atDay(1);
        LocalDate monthEnd = month.atEndOfMonth();

        List<UserTask> monthTasks = userTaskRepository.findByUser(user).stream()
                .filter(ut -> ut != null)
                .filter(ut -> "COMPLETED".equals(ut.getStatus()))
                .filter(ut -> {
                    if (ut.getCompletedAt() == null) {
                        return false;
                    }
                    LocalDate taskDate = ut.getCompletedAt().toLocalDate();
                    return !taskDate.isBefore(monthStart) && !taskDate.isAfter(monthEnd);
                })
                .collect(Collectors.toList());

        return monthTasks.stream()
                .map(ut -> {
                    if (ut == null || ut.getTask() == null) {
                        return BigDecimal.ZERO;
                    }
                    return Optional.ofNullable(ut.getTask().getCarbonPoints()).orElse(BigDecimal.ZERO);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // 创建排名用户信息（BigDecimal版本）- 修复空指针
    private Map<String, Object> createRankUserInfo(User user, String rankType) {
        if (user == null) {
            return new HashMap<>();
        }
        BigDecimal totalReduction = Optional.ofNullable(user.getTotalCarbonReduction()).orElse(BigDecimal.ZERO);
        return createRankUserInfo(user, rankType, totalReduction);
    }

    private Map<String, Object> createRankUserInfo(User user, String rankType, BigDecimal points) {
        if (user == null) {
            return new HashMap<>();
        }

        // 空值兜底
        points = Optional.ofNullable(points).orElse(BigDecimal.ZERO);
        BigDecimal totalReduction = Optional.ofNullable(user.getTotalCarbonReduction()).orElse(BigDecimal.ZERO);

        Map<String, Object> info = new HashMap<>();
        info.put("id", Optional.ofNullable(user.getId()).orElse(0L));
        info.put("username", Optional.ofNullable(user.getUsername()).orElse("未知用户"));
        info.put("avatar", Optional.ofNullable(user.getAvatar()).orElse(""));
        info.put("college", Optional.ofNullable(user.getCollege()).orElse("未知学院"));
        info.put("grade", Optional.ofNullable(user.getGrade()).orElse(""));
        info.put("points", points);
        info.put("totalCarbonReduction", totalReduction);
        info.put("rankType", rankType);

        // 计算等级 - 空值防护
        int level = points.divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN).intValue() + 1;
        if (level > 50) {
            level = 50;
        }
        info.put("level", level); // 最高50级

        return info;
    }

    // 创建分页响应 - 修复空指针 + 类型兼容
    private Map<String, Object> createRankResponse(List<Map<String, Object>> rankedUsers, int page, int size) {
        // 空值防护
        if (rankedUsers == null) {
            rankedUsers = new ArrayList<>();
        }
        if (page < 1) {
            page = 1;
        }
        if (size < 1) {
            size = 20;
        }

        int total = rankedUsers.size();
        int totalPages = 1;
        if (total == 0) {
            totalPages = 1;
        } else {
            totalPages = (int) Math.ceil((double) total / size);
        }

        // 计算分页
        int startIndex = (page - 1) * size;
        int endIndex = Math.min(startIndex + size, total);

        // 修复：替换Map.of()为HashMap
        Map<String, Object> result = new HashMap<>();
        if (startIndex >= total) {
            List<Map<String, Object>> emptyList = new ArrayList<>();
            result.put("users", emptyList);

            Map<String, Object> pagination = new HashMap<>();
            pagination.put("page", page);
            pagination.put("size", size);
            pagination.put("total", total);
            pagination.put("totalPages", totalPages);
            pagination.put("hasNext", false);
            pagination.put("hasPrevious", page > 1);
            result.put("pagination", pagination);

            return result;
        }

        List<Map<String, Object>> pagedUsers = rankedUsers.subList(startIndex, endIndex);

        // 为每个用户添加排名
        for (int i = 0; i < pagedUsers.size(); i++) {
            pagedUsers.get(i).put("rank", startIndex + i + 1);
        }

        result.put("users", pagedUsers);

        Map<String, Object> pagination = new HashMap<>();
        pagination.put("page", page);
        pagination.put("size", size);
        pagination.put("total", total);
        pagination.put("totalPages", totalPages);
        pagination.put("hasNext", endIndex < total);
        pagination.put("hasPrevious", page > 1);
        result.put("pagination", pagination);

        return result;
    }

    // 获取排名位置 - 修复空指针
    private int getRankPosition(List<User> rankedUsers, Long userId) {
        if (rankedUsers == null || rankedUsers.isEmpty() || userId == null) {
            return 0;
        }

        for (int i = 0; i < rankedUsers.size(); i++) {
            User u = rankedUsers.get(i);
            if (u != null && userId.equals(u.getId())) {
                return i + 1;
            }
        }
        return rankedUsers.size() + 1;
    }

    // 计算前百分比 - 修复空指针
    private BigDecimal calculateTopPercentage(int position, int total) {
        if (total == 0 || position <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal percentage = BigDecimal.valueOf(position)
                .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        return percentage;
    }
}