package com.richqi.auth.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import com.richqi.auth.security.JwtAuthenticationTokenFilter;
import com.richqi.auth.security.RestAuthenticationEntryPoint;
import com.richqi.auth.security.RestfulAccessDeniedHandler;

import java.util.List;

/**
 * Spring Security配置
 */
@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * 配置安全过滤器链
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        log.info("Configuring security filter chain...");
        log.info("Permitted paths: /, /chat/**, /auth/**, /api/v1/system/model/modalList, /system/model/**");
        
        httpSecurity
                // 关闭csrf
                .csrf(AbstractHttpConfigurer::disable)
                // 不使用session
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 请求授权
                .authorizeHttpRequests(authorize -> {
                    // 放行所有不需要认证的路径
                    authorize.requestMatchers(
                        "/",
                        "/chat/**",
                        "/favicon.ico",
                        "/auth/**",
                        "/api/v1/auth/**",
                        "/system/model/**",
                        "/api/v1/system/**",
                        "/swagger-ui.html",
                        "/swagger-resources/**",
                        "/webjars/**",
                        "/v3/**",
                        "/doc.html"
                    ).permitAll();
                    // 允许 CORS 预检请求
                    authorize.requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll();
                    
                    // 其他所有请求需要身份认证
                    authorize.anyRequest().authenticated();
                })
                // 禁用缓存
                .headers(headers -> headers.cacheControl(cache -> {}))
                // 添加JWT filter
                .addFilterBefore(jwtAuthenticationTokenFilter(), UsernamePasswordAuthenticationFilter.class)
                // 添加自定义未授权和未登录结果返回
                .exceptionHandling(exception -> exception
                        .accessDeniedHandler(restfulAccessDeniedHandler())
                        .authenticationEntryPoint(restAuthenticationEntryPoint())
                )
                // 添加跨域支持
                .cors(cors -> cors.configurationSource(request -> {
                    var corsConfig = new CorsConfiguration();
                    corsConfig.setAllowedOrigins(List.of("http://localhost:5173"));
                    corsConfig.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                    corsConfig.setAllowedHeaders(List.of("*"));
                    return corsConfig;
                }));

        return httpSecurity.build();
    }

    /**
     * 密码编码器
     * 使用固定的强度参数10，确保注册和登录使用相同的加密算法
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /**
     * 认证管理器
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    /**
     * JWT认证过滤器
     */
    @Bean
    public JwtAuthenticationTokenFilter jwtAuthenticationTokenFilter() {
        return new JwtAuthenticationTokenFilter();
    }

    /**
     * 自定义访问拒绝处理器
     */
    @Bean
    public RestfulAccessDeniedHandler restfulAccessDeniedHandler() {
        return new RestfulAccessDeniedHandler();
    }

    /**
     * 自定义未登录处理器
     */
    @Bean
    public RestAuthenticationEntryPoint restAuthenticationEntryPoint() {
        return new RestAuthenticationEntryPoint();
    }
}