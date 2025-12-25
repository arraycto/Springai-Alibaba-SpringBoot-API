package com.richqi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 模型配置类，动态读取application.yml中的模型配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "system")
public class ModelConfig {
    
    private Map<String, ModelInfo> models;
    
    @Data
    public static class ModelInfo {
        private String name;
        private String description;
        private String provider;
        private String modelName;
    }
}