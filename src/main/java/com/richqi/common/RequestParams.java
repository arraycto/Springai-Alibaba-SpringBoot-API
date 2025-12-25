package com.richqi.common;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

import lombok.Data; // 导入Lombok的@Data注解，用于自动生成getter、setter、toString等方法
/**
 * 请求参数类，用于封装API请求所需的所有参数
 */
@Data
public class RequestParams {
    /**
     * 消息列表，包含对话中的所有消息
     */
    private List<Message> messages;
    /**
     * 使用的模型名称
     */
    private String model;

    /**
     * 温度参数，控制输出的随机性
     */
    public Double temperature;
    /**
     * 最大令牌数，限制生成内容的长度
     */
    private Integer maxTokens;
    /**
     * 是否使用流式传输
     */
    private Boolean stream;
    /**
     * API密钥，用于身份验证
     */
    private  String apiKey;
    /**
     * 用户ID，用于标识不同用户
     */
    private Integer userId;
    /**
     * 会话ID，用于标识同一会话中的不同请求
     */
    private String sessionId;
    /**
     * 消息内部类，用于封装单条消息的角色和内容
     */
    @Getter
    @Setter
    public static class Message {
        /**
         * 消息发送者的角色（如：user、assistant等）
         */
        private String role;
        /**
         * 消息的具体内容
         */
        private String content;
    }
}
