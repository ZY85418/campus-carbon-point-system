package com.carbon.app.filter;

import com.carbon.app.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtFilter extends OncePerRequestFilter {

    // 1. 新增：添加日志对象（原有代码用了logger但未定义）
    private static final Logger logger = LoggerFactory.getLogger(JwtFilter.class);

    private final JwtUtil jwtUtil;

    public JwtFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {
        // 原有逻辑保留，仅优化异常处理
        final String authorizationHeader = request.getHeader("Authorization");

        String studentId = null;
        String jwt = null;

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            jwt = authorizationHeader.substring(7);
            try {
                studentId = jwtUtil.extractStudentId(jwt);
                // 2. 新增：解析role并存入request属性（供Controller直接使用，不改动原有认证逻辑）
                String role = jwtUtil.extractRole(jwt);
                request.setAttribute("userRole", role);
                logger.info("JWT解析成功 - studentId: {}, role: {}", studentId, role);
            } catch (Exception e) {
                logger.error("JWT解析失败: " + e.getMessage());
                // 解析失败不中断，继续放行（由Security规则处理）
            }
        }

        if (studentId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            if (jwtUtil.validateToken(jwt, studentId)) {
                UsernamePasswordAuthenticationToken authenticationToken =
                        new UsernamePasswordAuthenticationToken(studentId, null, null);
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }
        chain.doFilter(request, response);
    }

    // 修复：扩展放行范围，包含所有公开接口（避免无Token请求被拦截）
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        return path.contains("/api/user/login")
                || path.contains("/api/user/register")
                || path.startsWith("/api/test/")
                || path.startsWith("/api/task/all")
                || path.matches("/api/task/\\d+")
                || path.startsWith("/api/rank/total")
                || path.startsWith("/api/rank/weekly")
                || path.startsWith("/api/rank/monthly")
                || path.startsWith("/api/rank/college")
                || path.startsWith("/uploads/")
                // 3. 新增：放行任务状态接口（避免无Token时拦截，和角色显示相关）
                || path.startsWith("/api/task/all-with-user-status");
    }
}