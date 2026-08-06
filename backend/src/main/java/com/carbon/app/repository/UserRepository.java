package com.carbon.app.repository;

import com.carbon.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    // 通过学号查找用户
    Optional<User> findByStudentId(String studentId);

    // 检查学号是否已存在
    boolean existsByStudentId(String studentId);
}