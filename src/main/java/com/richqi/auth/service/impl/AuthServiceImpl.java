package com.richqi.auth.service.impl;

import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.richqi.auth.dto.LoginDTO;
import com.richqi.auth.dto.RegisterDTO;
import com.richqi.auth.entity.LoginUser;
import com.richqi.auth.entity.RoleDTO;
import com.richqi.auth.service.AuthService;
import com.richqi.auth.util.JwtTokenUtil;
import com.richqi.auth.vo.LoginVO;
import com.richqi.common.exception.BusinessException;
import com.richqi.auth.entity.User;
import com.richqi.auth.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * 认证服务实现类
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    @PostConstruct
    public void initAdminUser() {
        try {
            User admin = userRepository.findByUsername("admin");
            if (admin == null) {
                admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("123"));
                log.info("创建admin用户，加密密码: {}", admin.getPassword());
                admin.setEmail("admin@example.com");
                admin.setFullName("Administrator");
                userRepository.save(admin);
                log.info("创建admin用户成功");
            } else {
                log.info("admin用户已存在，密码: {}", admin.getPassword());
            }
        } catch (Exception e) {
            log.error("初始化admin用户失败", e);
        }
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        try {
            // 调试密码验证
            User dbUser = userRepository.findByUsername(loginDTO.getUsername());
            if (dbUser == null) {
                log.error("登录失败: 用户 {} 不存在", loginDTO.getUsername());
                throw new BusinessException("用户名或密码错误");
            }
            
            // 详细打印密码验证信息
            log.info("输入用户名: {}", loginDTO.getUsername());
            log.info("输入密码(原始): {}", loginDTO.getPassword());
            log.info("数据库存储密码: {}", dbUser.getPassword());
            boolean matches = passwordEncoder.matches(loginDTO.getPassword(), dbUser.getPassword());
            log.info("密码匹配结果: {}", matches);
            log.info("使用的PasswordEncoder: {}", passwordEncoder.getClass().getName());

            if (!matches) {
                log.error("密码验证失败: 输入密码与数据库存储密码不匹配");
                throw new BusinessException("用户名或密码错误");
            }

            // 1. 获取用户详情并生成token
            UserDetails userDetails = userDetailsService.loadUserByUsername(loginDTO.getUsername());
            String token = jwtTokenUtil.generateToken(userDetails);
            log.info("生成的JWT Token: {}", token);
            
            // 2. 构建登录用户信息
            LoginUser loginUser = LoginUser.builder()
                    .userId(dbUser.getId())
                    .username(userDetails.getUsername())
                    .token(token)
                    .expireTime(System.currentTimeMillis() + jwtTokenUtil.getExpiration() * 1000)
                    .loginTime(System.currentTimeMillis())
                    .build();
            
            // 3. 构建登录响应结果
            LoginVO loginVO = LoginVO.builder()
                    .access_token(token)
                    .token(token)
                    .userInfo(loginUser)
                    .build();
            
            log.info("构建的LoginVO: {}", loginVO);
            return loginVO;
        } catch (Exception e) {
            log.error("登录过程中发生异常", e);
            throw new BusinessException("登录失败");
        }
    }
    
    /**
     * 构建角色列表
     * 实际应用中应该从数据库获取
     */
    private List<RoleDTO> buildRoles() {
        List<RoleDTO> roles = new ArrayList<>();
        roles.add(RoleDTO.builder()
                .roleId(1L)
                .roleName("管理员")
                .roleKey("admin")
                .dataScope("1")
                .build());
        return roles;
    }

    @Override
    public void register(RegisterDTO registerDTO) {
        // 检查用户名是否已存在
        if (userRepository.findByUsername(registerDTO.getUsername()) != null) {
            throw new BusinessException("用户名已存在");
        }

        // 创建新用户
        User user = new User();
        user.setUsername(registerDTO.getUsername());
        user.setPassword(passwordEncoder.encode(registerDTO.getPassword()));
        user.setEmail(registerDTO.getEmail());
        user.setFullName(registerDTO.getFullName());

        // 保存用户
        userRepository.save(user);
    }
}