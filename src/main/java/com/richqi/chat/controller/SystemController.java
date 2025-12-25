package com.richqi.chat.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.richqi.chat.service.ChatSessionService;
import com.richqi.config.ModelConfig;

import java.util.*;


/**
 * 系统控制器类，处理系统相关的请求
 */
@RestController
@RequestMapping("/system")
public class SystemController {

    /**
     * 注入模型配置服务
     */
    @Autowired
    private ModelConfig modelConfig;
    
    /**
     * 注入会话服务
     */
    @Autowired
    private ChatSessionService chatSessionService;

    /**
     * 分页查询用户历史对话记录
     * @param userId 用户ID
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param isAsc 排序方式
     * @param orderByColumn 排序列
     * @return 分页结果
     */
    @GetMapping("/session/list")
    public Map<String, Object> getSessionList(
            @RequestParam("userId") Long userId,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "isAsc", defaultValue = "desc") String isAsc,
            @RequestParam(value = "orderByColumn", defaultValue = "createTime") String orderByColumn) {
        
        // 创建返回结果对象
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        
        // 调用服务层方法获取分页数据
        Map<String, Object> pageData = chatSessionService.getSessionListWithPagination(
                userId, pageNum, pageSize, isAsc, orderByColumn);
        result.put("data", pageData);
        
        return result;
    }

    /**
     * 删除指定会话
     * @param sessionId 会话ID
     * @return 操作结果
     */
    @DeleteMapping("/session/{sessionId}")
    public Map<String, Object> deleteSession(@PathVariable("sessionId") String sessionId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 调用服务层删除会话
            chatSessionService.deleteSession(sessionId);
            result.put("code", 200);
            result.put("message", "会话删除成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "删除会话失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 获取会话详情
     * @param sessionId 会话ID
     * @return 会话详情
     */
    @GetMapping("/session/{sessionId}")
    public Map<String, Object> getSessionDetail(@PathVariable("sessionId")  String sessionId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 调用服务层获取会话详情
            Map<String, Object> session = chatSessionService.getSessionById(sessionId);
            result.put("code", 200);
            result.put("message", "查询成功");
            result.put("data", session);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "查询会话失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 创建新会话
     * @param requestBody 包含sessionTitle和userId的请求体
     * @return 创建的会话信息
     */
    @PutMapping("/session")
    public Map<String, Object> updateSession(
        @RequestBody Map<String, Object> requestBody) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 验证请求体参数
            if (!requestBody.containsKey("id") || !requestBody.containsKey("sessionTitle")) {
                result.put("code", 400);
                result.put("message", "缺少必要参数: id或sessionTitle");
                return result;
            }
            
            // 获取会话ID和标题
            String sessionId = (String) requestBody.get("id");
            String sessionTitle = (String) requestBody.get("sessionTitle");
            
            // 调用服务层更新会话
            Map<String, Object> session = chatSessionService.updateSession(sessionId, sessionTitle);
            result.put("code", 200);
            result.put("message", "会话更新成功");
            result.put("data", session);
        } catch (ClassCastException e) {
            result.put("code", 400);
            result.put("message", "参数类型错误");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新会话失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 创建新会话
     * @param requestBody 包含会话信息的请求体
     * @param authorization 授权令牌
     * @return 创建的会话信息
     */
    @PostMapping("/session")
    public Map<String, Object> createSession(
            @RequestBody Map<String, Object> requestBody,
            @RequestHeader(name = "authorization", required = false) String authorization) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 验证请求体参数
            if (!requestBody.containsKey("sessionTitle") || !requestBody.containsKey("userId")) {
                result.put("code", 400);
                result.put("message", "缺少必要参数: sessionTitle或userId");
                return result;
            }
            
            // 获取会话信息
            String sessionTitle = (String) requestBody.get("sessionTitle");
            Long userId = ((Number) requestBody.get("userId")).longValue();
            String sessionId = (String) requestBody.get("sessionId");
            // 可选：验证授权令牌
            if (authorization != null && authorization.startsWith("Bearer ")) {
                String token = authorization.substring(7);
                // 这里可以添加令牌验证逻辑
            }
            
            // 调用服务层创建会话
            Map<String, Object> session = chatSessionService.createSession(sessionTitle, userId,sessionId);
            result.put("code", 200);
            result.put("message", "会话创建成功");
            result.put("data", session);
        } catch (ClassCastException e) {
            result.put("code", 400);
            result.put("message", "参数类型错误");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "创建会话失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 获取模型列表
     * @return 模型列表
     */
    @GetMapping("/model/modelList")
    public Map<String, Object> getModalList() {
        // 创建返回结果对象
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        
        // 创建模型列表
        List<Map<String, String>> models = new ArrayList<>();
        
        // 动态读取所有配置的模型
        if (modelConfig.getModels() != null) {
            for (Map.Entry<String, ModelConfig.ModelInfo> entry : modelConfig.getModels().entrySet()) {
                String modelCode = entry.getKey();
                ModelConfig.ModelInfo modelInfo = entry.getValue();
                
                // 创建模型信息映射
                Map<String, String> model = new HashMap<>();
                model.put("code", modelCode);
                model.put("name", modelInfo.getName());
                model.put("description", modelInfo.getDescription());
                model.put("provider", modelInfo.getProvider());
                model.put("modelName", modelInfo.getModelName());
                models.add(model);
            }
        }
        
        result.put("data", models);
        return result;
    }
    
    /**
     * 获取会话消息列表
     * @param sessionId 会话ID
     * @return 消息列表
     */
    @GetMapping("/message/list")
    public Map<String, Object> getMessageList(
            @RequestParam("sessionId") String sessionId) {
        
        // 获取消息列表
        List<Map<String, Object>> messages = chatSessionService.getMessageList(sessionId);
        
        // 解析content字段中的JSON字符串为实际JSON对象
        for (Map<String, Object> message : messages) {
            Object content = message.get("content");
            if (content instanceof String) {
                String contentStr = (String) content;
                try {
                    // 尝试解析JSON字符串
                    Object parsedContent = new com.fasterxml.jackson.databind.ObjectMapper().readValue(contentStr, Object.class);
                    message.put("content", parsedContent);
                } catch (Exception e) {
                    // 如果解析失败，保持原样
                    System.err.println("解析content JSON失败: " + e.getMessage());
                }
            }
        }
        
        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("total", messages.size());
        result.put("rows", messages);
        result.put("code", 200);
        result.put("msg", "查询成功");
        return result;
    }
}