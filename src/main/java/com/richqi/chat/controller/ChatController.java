package com.richqi.chat.controller;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import com.richqi.chat.service.ChatSessionService;
import com.richqi.common.RequestParams;
import reactor.core.publisher.Flux;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.annotation.security.PermitAll;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.databind.ObjectMapper;


/**
 * 聊天控制器类，处理所有与聊天相关的HTTP请求
 * 使用CrossOrigin注解允许跨域请求，来源为http://localhost:5173
 */
@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/chat")
public class ChatController {

    // 依赖注入的聊天客户端、聊天模型、对象映射器和聊天会话服务
    private final ChatClient chatClient;
    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;
    private final ChatSessionService chatSessionService;
    
    // 从配置文件中读取的配置值
    @Value("${spring.ai.platform:siliconflow}")
    private String platform;

    @Value("${spring.ai.siliconflow.chat.options.model:deepseek-ai/DeepSeek-R1}")
    private String siliconflowModel;

    @Value("${spring.ai.siliconflow.chat.options.baseUrl:https://api.siliconflow.cn/v1/chat/completions}")
    private  String baseUrl;
    @Value("${spring.ai.siliconflow.chat.options.temperature:0.7}")
    private Double siliconflowTemperature;

    @Value("${spring.ai.siliconflow.chat.options.max-tokens:2048}")
    private Integer siliconflowMaxTokens;

    @Value("${spring.ai.siliconflow.api-key:}")
    private String siliconflowApiKey;

    /**
     * 构造函数，初始化控制器所需的依赖
     * @param builder 聊天客户端构建器
     * @param chatModel 聊天模型
     * @param chatSessionService 聊天会话服务
     */
    public ChatController(ChatClient.Builder builder,
                         @Qualifier("chatModel") ChatModel chatModel,
                         ChatSessionService chatSessionService) {
        this.objectMapper = new ObjectMapper();
        this.chatModel = chatModel;
        this.chatSessionService = chatSessionService;
        
        // 仅使用 SiliconFlow 平台
        this.chatClient = builder.build();
    }


    /**
     * 处理文本聊天请求的POST方法
     * @param request 请求参数，包含消息和模型信息
     * @param response HTTP响应对象
     * @return 聊天响应文本
     */
    @RequestMapping(value = "/text", method = RequestMethod.POST)
    public String chat(@RequestBody RequestParams request, HttpServletResponse response) {
        // 设置字符编码，避免乱码
        response.setCharacterEncoding("UTF-8");

        // 设置默认模型
        String model = request.getModel();
        if (StrUtil.isEmpty(model)) {
            // 使用配置文件中的默认模型
            model = siliconflowModel;
        }
        
        // 从messages中提取用户输入
        StringBuilder promptBuilder = new StringBuilder();
        if (request.getMessages() != null && !request.getMessages().isEmpty()) {
            for (RequestParams.Message message : request.getMessages()) {
                if (message != null && "user".equals(message.getRole()) && message.getContent() != null) {
                    promptBuilder.append(message.getContent());
                }
            }
        }
        String userInput = promptBuilder.toString();
        
        // 如果没有用户输入，返回默认响应
        if (StrUtil.isEmpty(userInput)) {
            return "请提供有效的用户输入";
        }
        
        // 仅使用 SiliconFlow 平台
        return chatClient.prompt().user(userInput)
                .options(OpenAiChatOptions.builder()
                        .model(model)
                        .temperature(siliconflowTemperature)
                        .maxTokens(siliconflowMaxTokens)
                        .build())
                .call()
                .content();
    }


    /**
     * 处理模板聊天请求的GET方法
     * @param input 用户输入文本
     * @param model 指定的模型名称（可选）
     * @param platform 指定的平台（可选）
     * @param response HTTP响应对象
     * @return 聊天响应文本
     */
    @RequestMapping(value = "/template")
    public String chatTemp(@RequestParam(name = "input") String input, 
                          @RequestParam(name = "model", required = false) String model,
                          @RequestParam(name = "platform", required = false) String platform,
                          HttpServletResponse response) {
        response.setCharacterEncoding("UTF-8");
        input = URLDecoder.decode(input, StandardCharsets.UTF_8);
        
        // 如果没有指定模型，使用默认模型
        if (StrUtil.isEmpty(model)) {
            model = siliconflowModel;
        }
        
        // 直接使用用户输入，不添加系统提示词
        return chatClient.prompt().user(input)
                .options(OpenAiChatOptions.builder()
                        .model(model)
                        .temperature(siliconflowTemperature)
                        .maxTokens(siliconflowMaxTokens)
                        .build())
                .call()
                .content();
    }

    /**
     * 流式对话接口，支持SSE（Server-Sent Events）
     * @param requestParams 请求参数，包含会话和消息信息
     * @param authorization 认证令牌
     * @param response HTTP响应对象
     * @return 流式响应文本
     */
   @PermitAll
   @RequestMapping(value = {"/send", "/chat/send"}, produces = "text/event-stream;charset=UTF-8", method = {RequestMethod.GET, RequestMethod.POST})
    public Flux<String> send(
            @RequestBody(required = false) RequestParams requestParams,
            @RequestHeader(name = "authorization", required = false) String authorization,
            HttpServletResponse response) {
       // 确保设置正确的SSE响应头
       response.setContentType("text/event-stream");
       response.setCharacterEncoding("UTF-8");
       response.setHeader("Cache-Control", "no-cache");
       response.setHeader("Connection", "keep-alive");
       response.setHeader("X-Accel-Buffering", "no"); // 禁用代理缓冲

       // 解析前端传来的授权Token（可选）
       String bearerToken = null;
       if (StrUtil.isNotEmpty(authorization) && authorization.startsWith("Bearer ")) {
           bearerToken = authorization.substring(7);
       }

       // 从请求体解析输入与会话信息
       String input = null;

       // 从RequestParams中提取用户输入和模型
       final String sessionId = requestParams != null ? requestParams.getSessionId() : null;
       final Integer userId = requestParams != null ? requestParams.getUserId() : null;
       final String userMessage;
       final String modelName;
       
       // 提取用户输入
       if (requestParams != null && requestParams.getMessages() != null && !requestParams.getMessages().isEmpty()) {
           // 只取最后一条用户消息，避免拼接问题
           String lastUserMessage = null;
           for (RequestParams.Message message : requestParams.getMessages()) {
               if (message != null && "user".equals(message.getRole()) && message.getContent() != null) {
                   lastUserMessage = message.getContent();
               }
           }
           userMessage = lastUserMessage;
           input = lastUserMessage;
       } else {
           userMessage = null;
       }

       // 设置模型名称
       modelName = requestParams != null && StrUtil.isNotEmpty(requestParams.getModel()) 
           ? requestParams.getModel() 
           : siliconflowModel;

       // 处理input为null或空字符串的情况
       if (StrUtil.isEmpty(input)) {
           // 返回错误信息而不是尝试处理空输入
           return Flux.just("{\"error\": \"输入内容不能为空\"}\n\n", "data: [DONE]\n\n");
       }

       // 使用前端传入的模型名称
       final String finalModelName = modelName;
       final String finalInput = input;
       final String finalSessionId = sessionId;
       final Integer finalUserId = userId;
       final String finalUserMessage = userMessage;

       // 直接使用用户传入的request作为请求体
       requestParams.setModel(modelName);
       requestParams.setTemperature(siliconflowTemperature);
       requestParams.setMaxTokens(siliconflowMaxTokens);
       requestParams.setStream(true);
       WebClient webClient = WebClient.builder()
               .baseUrl(baseUrl)
               .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
               .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
               .build();

       // 用于收集AI回复内容
       StringBuilder aiResponseBuilder = new StringBuilder();

       return webClient.post()
               .header("Authorization", "Bearer " + (siliconflowApiKey != null ? siliconflowApiKey : ""))
               .bodyValue(requestParams)
               .retrieve()
               .bodyToFlux(String.class)
               .map(data -> {
                   // 收集AI回复内容，排除[DONE]标记
                   if (data != null && !data.contains("[DONE]")) {
                       try {
                           // 解析JSON数据
                           String jsonStr = data.replaceFirst("^data:\\s*", "");
                           JsonNode jsonNode = objectMapper.readTree(jsonStr);
                           // 提取实际回复内容
                           String content = jsonNode.path("choices")
                                   .path(0)
                                   .path("delta")
                                   .path("content")
                                   .asText("");
                           if (!content.isEmpty()) {
                               aiResponseBuilder.append(content);
                           }
                       } catch (Exception e) {
                           System.err.println("解析AI响应失败: " + e.getMessage());
                       }
                   }
                   return data + "";
               })
               .doOnComplete(() -> {
                   // 存储用户消息和AI响应到数据库
                   if (requestParams != null && requestParams.getMessages() != null) {
                       // 直接使用final变量
                       if (StrUtil.isNotEmpty(finalUserMessage) && StrUtil.isNotEmpty(finalSessionId) && finalUserId != null) {
                           try {
                               // 参考下面的格式存储用户信息：[{"contents":[{"text":"您好","type":"TEXT"}],"type":"USER"},{"text":"\n\n您好！很高兴为您服务，请问有什么可以帮助您的吗？","type":"AI"}]
                               // 直接使用收集的纯文本内容
                               chatSessionService.saveMessage(finalSessionId, finalUserId, "AI", finalUserMessage, aiResponseBuilder.toString());
                           } catch (Exception e) {
                               System.err.println("保存消息失败: " + e.getMessage());
                           }
                       }
                   }
               })
               .concatWithValues("[DONE]");
   }

}