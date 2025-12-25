package com.richqi.auth.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.richqi.auth.entity.LoginUser;

/**
 * 登录响应结果
 * 该类用于封装登录成功后返回给客户端的数据
 * 使用了Lombok注解简化代码，包括@Data、@Builder、@NoArgsConstructor和@AllArgsConstructor
 */
@Data  // 自动生成getter、setter、toString等方法
@Builder  // 提供建造者模式，支持链式调用
@NoArgsConstructor  // 生成无参构造方法
@AllArgsConstructor // 生成包含所有参数的构造方法
public class LoginVO {

    /**
     * 访问令牌
     * 用于API访问认证的令牌字符串
     */
    private String access_token;

    /**
     * 令牌
     * 另一种形式的认证令牌
     */
    private String token;

    /**
     * 用户信息
     * 包含用户详细信息的LoginUser对象
     */
    private LoginUser userInfo;
}