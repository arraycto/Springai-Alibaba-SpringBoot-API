package com.richqi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Spring AI Alibaba 应用程序主类
 * 该类是应用程序的入口点，使用了Spring Boot的自动配置功能
 */
@SpringBootApplication  // Spring Boot应用程序的主注解，启用自动配置和组件扫描
@ConfigurationPropertiesScan  // 启用对@ConfigurationProperties注解类的扫描
public class SpringAiAlibabaApplication {  // 应用程序主类
    /**
     * 程序主方法，应用程序的入口点
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        // 使用SpringApplication.run()方法启动Spring Boot应用程序
        SpringApplication.run(SpringAiAlibabaApplication.class, args);
    }
}
