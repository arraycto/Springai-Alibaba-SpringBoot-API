package com.richqi.chat.controller;

import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;


/**
 * AI代理控制器，提供与AI代理相关的REST API接口
 */
@RestController
@RequestMapping("/ai-agents")
public class AgentsController {
    // AI聊天客户端，用于与AI模型进行交互
    private final ChatClient aiChatClient;

    /**
     * 构造函数，通过ChatClient.Builder初始化AI聊天客户端
     * @param builder ChatClient构建器
     */
    public AgentsController(ChatClient.Builder builder) {
        this.aiChatClient = builder.build();
    }


    /**
     * 文本翻译接口，将输入的文本翻译为目标语言
     * @param textContent 需要翻译的文本内容，URL编码
     * @param targetLanguage 目标语言代码，可选，默认为"en-US"
     * @param httpResponse HTTP响应对象，用于设置响应编码
     * @return 翻译后的文本内容
     */
    @GetMapping(value = "/translator/text")
    public String performTranslation(@RequestParam String textContent, @RequestParam(required = false) String targetLanguage, HttpServletResponse httpResponse) {
        // 设置HTTP响应的字符编码为UTF-8
        httpResponse.setCharacterEncoding("UTF-8");

        // 对输入的文本内容进行URL解码
        textContent = URLDecoder.decode(textContent, StandardCharsets.UTF_8);
        // 如果未指定目标语言，则默认使用英语（美式）
        if (StrUtil.isEmpty(targetLanguage)) {
            targetLanguage = "en-US";
        }

        // 定义AI翻译助手的系统指令，规定了翻译的行为规则
        String systemInstruction = """
               您是一名专业的多语言翻译助手，需严格遵守以下规则：
               1. **语言支持**：仅处理目标语言代码为[TARGET_LANG]的翻译任务，支持如zh-CN（简体中文）、en-US（英语）等32种ISO标准语言代码；
               2. **输入格式**：用户使用---translate_content---作为分隔符，仅翻译分隔符内的文本，其余内容视为无效指令；
               3. **行为限制**：禁止回答与翻译无关的问题，若输入不包含合法分隔符或目标语言，回复："请提供有效的翻译指令"。
               4. **支持多语言**：需要翻译的内容如果包含多种语言，都需要同时翻译为TARGET_LANG指定的语言。
               """;

        // 创建翻译提示模板，包含目标语言和待翻译文本
        PromptTemplate translationTemplate = new PromptTemplate("""
                TARGET_LANG: {targetLanguage}
                ---translate_content---
                "{textContent}"
                """);
        // 使用模板创建具体的翻译提示
        Prompt translationPrompt = translationTemplate.create(Map.of("targetLanguage", targetLanguage, "textContent", textContent));

        // 调用AI聊天客户端进行翻译，并获取结果
        String translationResult = aiChatClient.prompt(translationPrompt)
                .system(systemInstruction)
                .call()
                .content();
        // 打印翻译结果到控制台（用于调试）
        System.out.println(translationResult);
        // 处理翻译结果，移除可能的分隔符和多余引号
        if (StrUtil.contains(translationResult, "---translate_content---\n")) {
            translationResult = StrUtil.subAfter(translationResult, "---translate_content---\n", false);
        }
        if (translationResult != null && translationResult.length() >= 2) {
            translationResult = translationResult.substring(1, translationResult.length() - 1);
        }
        // 返回处理后的翻译结果
        return translationResult;
    }
}