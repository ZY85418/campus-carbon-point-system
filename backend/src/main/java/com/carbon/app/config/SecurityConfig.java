package com.carbon.app.config;

import com.carbon.app.filter.JwtFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    // 构造函数注入JwtFilter
    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // 修复：显式指定前端域名（避免通配符+凭证冲突）
        // 开发环境：localhost:5173，生产环境替换为实际域名
        config.addAllowedOrigin("http://localhost:5173");
        // 允许的请求方法
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // 允许所有请求头（包含Authorization、Content-Type等）
        config.addAllowedHeader("*");
        // 允许携带Cookie/Token等凭证（和前端withCredentials对应）
        config.setAllowCredentials(true);
        // 预检请求缓存时间（减少OPTIONS请求）
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // 所有接口应用跨域规则
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /**
     * 核心权限配置：修复规则优先级问题，确保放行接口真正生效
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 启用自定义跨域配置
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // 禁用CSRF（JWT场景无需）
                .csrf(csrf -> csrf.disable())
                // 无状态会话（JWT核心要求，避免创建SESSION）
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 接口权限规则（严格按「精确→模糊」顺序配置）
                .authorizeHttpRequests(auth -> auth
                        // ===================== 1. 完全放行的接口（无需登录）=====================
                        // 静态资源/非API请求（前端页面、JS/CSS等）
                        .requestMatchers(request -> !request.getRequestURI().startsWith("/api")).permitAll()
                        // 用户登录/注册
                        .requestMatchers("/api/user/login").permitAll()
                        .requestMatchers("/api/user/register").permitAll()
                        // 测试接口
                        .requestMatchers("/api/test/**").permitAll()
                        // 任务公开接口（必须放在/api/task/**之前！）
                        .requestMatchers("/api/task/all").permitAll()
                        .requestMatchers("/api/task/{id}").permitAll()
                        // 排行榜公开接口
                        .requestMatchers("/api/rank/total").permitAll()
                        .requestMatchers("/api/rank/weekly").permitAll()
                        .requestMatchers("/api/rank/monthly").permitAll()
                        .requestMatchers("/api/rank/college").permitAll()
                        // 上传文件访问（前端直接访问图片）
                        .requestMatchers("/uploads/**").permitAll()

                        // ===================== 2. 需要登录的接口（认证即可）=====================
                        // 用户个人信息
                        .requestMatchers("/api/user/info/**").authenticated()
                        .requestMatchers("/api/user/**").authenticated()
                        // 任务操作（提交/批量/审核等，需登录）
                        .requestMatchers("/api/task/**").authenticated()
                        // 仪表盘/个人排名/文件上传
                        .requestMatchers("/api/dashboard/**").authenticated()
                        .requestMatchers("/api/rank/my").authenticated()
                        .requestMatchers("/api/file/**").authenticated()

                        // ===================== 3. 兜底规则（所有未匹配的API需登录）=====================
                        .anyRequest().authenticated()
                )
                // 禁用表单登录/HTTP Basic（前后端分离用JWT）
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                // 添加JWT过滤器（在用户名密码过滤器之前执行）
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}