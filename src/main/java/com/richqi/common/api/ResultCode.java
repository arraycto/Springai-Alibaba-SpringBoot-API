package com.richqi.common.api;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    /**
     * 成功
     */
    SUCCESS(200, "操作成功"),

    /**
     * 失败
     */
    ERROR(500, "操作失败"),

    /**
     * 未授权
     */
    UNAUTHORIZED(401, "暂未登录或token已过期"),

    /**
     * 无权限
     */
    FORBIDDEN(403, "没有相关权限"),

    /**
     * 参数校验失败
     */
    VALIDATE_FAILED(400, "参数检验失败");

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 提示信息
     */
    private final String message;
}