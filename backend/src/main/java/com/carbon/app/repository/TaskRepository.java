package com.carbon.app.repository;

import com.carbon.app.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // 根据状态查找任务
    List<Task> findByStatus(String status);

    // 根据任务类型查找
    List<Task> findByTaskType(String taskType);

    // 查找活跃任务
    List<Task> findByStatusOrderByCreatedAtDesc(String status);

    // 根据难度查找
    List<Task> findByDifficulty(String difficulty);

    // 查找积分范围的任务
    @Query("SELECT t FROM Task t WHERE t.carbonPoints BETWEEN ?1 AND ?2 AND t.status = 'ACTIVE'")
    List<Task> findTasksByCarbonPointsRange(Double minPoints, Double maxPoints);
}