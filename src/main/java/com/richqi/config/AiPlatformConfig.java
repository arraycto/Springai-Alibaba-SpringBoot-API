package com.richqi.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.document.Document;
import java.util.List;
import java.util.ArrayList;

/**
 * AI 平台配置类，仅支持硅基流动平台
 *
 * @author: zlt
 * @date: 2025/9/16
 */
@Configuration
public class AiPlatformConfig {

    @Value("${spring.ai.platform:siliconflow}")
    private String platform;

    @Value("${spring.ai.siliconflow.api-key:}")
    private String siliconflowApiKey;

    @Value("${spring.ai.siliconflow.base-url:https://api.siliconflow.cn}")
    private String siliconflowBaseUrl;

    @Value("${spring.ai.siliconflow.chat.options.model:Qwen/Qwen2-7B-Instruct}")
    private String siliconflowModel;

    @Value("${spring.ai.siliconflow.chat.options.temperature:0.7}")
    private Double siliconflowTemperature;

    @Value("${spring.ai.siliconflow.chat.options.max-tokens:2048}")
    private Integer siliconflowMaxTokens;

    @Bean
    @ConditionalOnMissingBean
    public ChatModel chatModel() {
        // 仅使用硅基流动配置 (使用OpenAI兼容接口)
        OpenAiApi openAiApi = new OpenAiApi(siliconflowBaseUrl, siliconflowApiKey);
        return new OpenAiChatModel(openAiApi,
                OpenAiChatOptions.builder()
                        .model(siliconflowModel)
                        .temperature(siliconflowTemperature)
                        .maxTokens(siliconflowMaxTokens)
                        .build());
    }

    @Bean
    @ConditionalOnMissingBean
    public EmbeddingModel embeddingModel() {
        // 仅使用硅基流动配置 (使用OpenAI兼容接口)
        OpenAiApi openAiApi = new OpenAiApi(siliconflowBaseUrl, siliconflowApiKey);
        return new OpenAiEmbeddingModel(openAiApi);
    }
}