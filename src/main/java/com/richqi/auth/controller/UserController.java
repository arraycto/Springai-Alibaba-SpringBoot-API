package com.richqi.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.richqi.auth.dto.LoginDTO;
import com.richqi.auth.dto.RegisterDTO;
import com.richqi.auth.service.AuthService;
import com.richqi.auth.vo.LoginVO;
import com.richqi.common.api.ApiResult;

/**
 * 用户认证控制器
 */
@Tag(name = "用户认证", description = "用户登录认证相关接口")
@RestController
@RequestMapping("/auth")
@Validated
public class UserController {

    // 添加日志记录器
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private AuthService authService;

    /**
     * 用户登录
     *
     * @param loginDTO 登录请求参数
     * @return 登录结果
     */
    @Operation(summary = "用户登录", description = "通过用户名和密码进行登录认证")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "登录成功", 
                content = @Content(mediaType = "application/json", 
                schema = @Schema(implementation = LoginVO.class))),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "401", description = "用户名或密码错误")
    })
    @PostMapping("/login")
    public ApiResult<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        // 调用认证服务进行登录认证
        // 添加调试日志
        log.info("用户登录: {}", loginDTO);
        LoginVO loginVO = authService.login(loginDTO);
        return ApiResult.success(loginVO);
    }

    /**
     * 用户注册
     *
     * @param registerDTO 注册请求参数
     * @return 注册结果
     */
    @Operation(summary = "用户注册", description = "注册新用户")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "注册成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "409", description = "用户名已存在")
    })
    @PostMapping("/register")
    public ApiResult<Void> register(@Valid @RequestBody RegisterDTO registerDTO) {
        authService.register(registerDTO);
        return ApiResult.success();
    }
}