package com.richqi.chat.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


@RestController
@RequestMapping("/tools")
public class ToolsController {

    private final ChatClient client;          // 智能对话客户端，用于处理AI对话
    private ChatMemory memoryStore;           // 对话记录存储，用于保存会话历史
    private MessageChatMemoryAdvisor memoryAssistant; // 记忆功能助手，用于管理对话上下文

    /**
     * 初始化控制器组件

     * 构建对话客户端并初始化记忆功能
     * @param clientBuilder 对话客户端构建器，用于配置和创建对话客户端
     */
    public ToolsController(ChatClient.Builder clientBuilder) {
        // 创建内存存储实例，用于存储对话历史
        this.memoryStore = new InMemoryChatMemory();
        // 初始化记忆助手，配置记忆功能
        this.memoryAssistant = new MessageChatMemoryAdvisor(memoryStore);
        // 构建客户端，并设置默认的记忆助手
        this.client = clientBuilder.defaultAdvisors(memoryAssistant).build();
    }

    /**
     * 处理用户文本对话请求

     * 接收用户输入并返回AI生成的回复
     * @param userMessage 用户输入的消息，需要AI处理的文本内容
     * @param sessionId 会话标识符，用于区分不同的对话会话
     * @param response HTTP响应对象，用于配置响应参数
     * @return AI生成的回复文本，基于用户输入和上下文生成的响应
     */
    @GetMapping(value = "/chat/text")
    public String handleUserMessage(@RequestParam String userMessage, String sessionId, HttpServletResponse response) {
        // 配置响应参数，设置字符编码和内容类型
        configureResponse(response);

        // 创建工具实例，提供日期和天气查询功能
        var tools = new ChatTools();

        // 处理对话请求，使用客户端生成回复
        return client.prompt()
                .user(userMessage)  // 设置用户输入
                .tools(tools)       // 注册可用工具
                .advisors(spec -> spec
                        .param(MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, sessionId))  // 设置会话ID
                .call()              // 执行对话
                .content();          // 获取回复内容
    }

    /**
     * 配置HTTP响应参数

     * 设置响应的字符编码和内容类型
     * @param response 响应对象，需要配置的HTTP响应
     */
    private void configureResponse(HttpServletResponse response) {
        response.setCharacterEncoding("UTF-8");           // 设置字符编码为UTF-8
        response.setContentType("text/plain;charset=UTF-8");  // 设置内容类型为纯文本，使用UTF-8编码
    }

    /**
     * 对话工具集
     * 提供日期和天气信息查询功能，作为AI的可用工具
     */
    public static class ChatTools {

        /**
         * 查询当前日期

         * 提供获取当前日期的功能，返回格式化的日期字符串
         * @return 格式化的当前日期，格式为"yyyy年MM月dd日"
         */
        @Tool(description = "获取今天日期")
        public String queryTodayDate() {
            System.out.println("执行日期查询操作");  // 输出日志，记录工具调用
            return formatCurrentDate();  // 调用日期格式化方法
        }

        /**
         * 格式化当前日期

         * 将当前日期格式化为中文格式
         * @return 格式化后的日期字符串，格式为"yyyy年MM月dd日"
         */
        private String formatCurrentDate() {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy年MM月dd日");  // 创建日期格式化器
            return LocalDate.now().format(formatter);  // 获取当前日期并格式化
        }

        /**
         * 查询指定地点的温度信息

         * 根据提供的地点和日期查询温度信息
         * @param query 位置和日期查询参数，包含地点和日期信息
         * @return 温度信息描述，包含地点和日期的温度信息
         */
        @Tool(description = "获取指定地区的温度")
        public String queryTemperature(LocationDateQuery query) {
            System.out.println("执行温度查询 - 地区: " + query.place() + ", 日期: " + query.queryDate());  // 输出日志
            // 模拟返回温度数据，实际应用中应调用天气API获取真实数据
            return query.queryDate() + " " + query.place() + "的温度约为20°C";
        }

        /**
         * 位置日期查询参数

         * 用于封装查询温度所需的地点和日期信息
         * @param place 查询地点，要查询温度的具体位置
         * @param queryDate 查询日期，要查询温度的具体日期
         */
        public record LocationDateQuery(String place, String queryDate) {}
    }
}
