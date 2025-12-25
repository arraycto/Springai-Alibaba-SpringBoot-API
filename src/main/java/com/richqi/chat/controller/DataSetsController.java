package com.richqi.chat.controller;

import com.richqi.chat.entity.QueryParam;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 数据集控制器类
 * 提供数据集相关的RESTful API接口
 */
@RestController
@RequestMapping("/datasets")
public class DataSetsController {
    // AI聊天客户端，用于处理自然语言交互
    private final ChatClient aiChatClient;

    // 文档向量存储，用于增强问答功能（可选依赖）
    @Autowired(required = false)
    private VectorStore documentVectorStore;

    /**
     * 构造函数
     * @param builder ChatClient构建器
     * @param vectorStore 向量存储（可选依赖）
     */
    public DataSetsController(ChatClient.Builder builder, @Autowired(required = false) VectorStore vectorStore) {
        ChatClient.Builder chatBuilder = builder;
        
        // 配置向量存储增强问答功能（当向量存储可用时）
        if (vectorStore != null) {
            SearchRequest searchRequest = SearchRequest.builder().build();
            chatBuilder.defaultAdvisors(
                    new QuestionAnswerAdvisor(vectorStore, searchRequest)
            );
        }
        
        this.aiChatClient = chatBuilder.build();
    }

    /**
     * 文本搜索接口
     * @param query 搜索查询字符串
     * @param httpResponse HTTP响应对象
     * @return 返回查询参数列表
     */
    @GetMapping(value = "/query/text")
    public List<QueryParam> performTextSearch(@RequestParam String query, HttpServletResponse httpResponse) {
        // 设置响应编码
        httpResponse.setCharacterEncoding("UTF-8");
        
        // 构建搜索提示模板
        PromptTemplate searchTemplate = new PromptTemplate("[search_content]: {search}");
        Map<String, Object> params = new HashMap<>();
        params.put("query", query);
        Prompt searchPrompt = searchTemplate.create(params);

        // 执行搜索并返回结果
        return aiChatClient.prompt(searchPrompt)
                .call()
                .entity(new ParameterizedTypeReference<List<QueryParam>>() {});
    }


}
