package com.carbon.app.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users") // 重点：明确指定表名为users，不是默认的user
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", unique = true, nullable = false, length = 50)
    private String studentId;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(name = "username", length = 50)
    private String username;

    @Column(name = "avatar", length = 255)
    private String avatar;

    @Column(name = "college", length = 100)
    private String college;

    @Column(name = "grade", length = 50)
    private String grade;

    @Column(name = "carbon_points", precision = 10, scale = 2)
    private BigDecimal carbonPoints = BigDecimal.ZERO;

    @Column(name = "total_carbon_reduction", precision = 10, scale = 2)
    private BigDecimal totalCarbonReduction = BigDecimal.ZERO;

    @Column(name = "role", length = 20, nullable = false)
    private String role = "USER";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}