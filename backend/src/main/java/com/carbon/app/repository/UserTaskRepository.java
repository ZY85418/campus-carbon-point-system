package com.carbon.app.repository;

import com.carbon.app.entity.Task;
import com.carbon.app.entity.User;
import com.carbon.app.entity.UserTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserTaskRepository extends JpaRepository<UserTask, Long> {

    // 查找用户的所有任务记录
    List<UserTask> findByUser(User user);

    // 查找用户特定任务记录（移除全类名，简化写法）
    Optional<UserTask> findByUserAndTask(User user, Task task);

    // 查找用户今天是否已完成某个任务（参数命名更清晰）
    @Query("SELECT ut FROM UserTask ut WHERE ut.user = :user AND ut.task = :task AND DATE(ut.completedAt) = :date")
    Optional<UserTask> findUserTaskByUserAndTaskAndDate(User user, Task task, LocalDate date);

    // 查找用户特定状态的任务
    List<UserTask> findByUserAndStatus(User user, String status);

    // 统计用户完成的任务数量
    Long countByUserAndStatus(User user, String status);

    // 查找用户今天完成的所有任务（参数命名更清晰）
    @Query("SELECT ut FROM UserTask ut WHERE ut.user = :user AND DATE(ut.completedAt) = :date")
    List<UserTask> findUserTasksByUserAndDate(User user, LocalDate date);
}