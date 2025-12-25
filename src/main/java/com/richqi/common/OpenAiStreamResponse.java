package com.richqi.common;

import lombok.Getter;
import lombok.Setter;
import java.util.List;
import java.util.UUID;

/**
 * OpenAI格式的流式响应包装器
 */
@Getter
@Setter
public class OpenAiStreamResponse {
    private String id;
    private String object;
    private long created;
    private String model;
    private List<Choice> choices;
    private String system_fingerprint;
    private Usage usage;
    private SlaMetrics sla_metrics;
    
    @Getter
    @Setter
    public static class Choice {
        private int index;
        private Delta delta;
        private String finish_reason;
        private ContentFilterResults content_filter_results;
        
        @Getter
        @Setter
        public static class Delta {
            private String content;
            private String role;
            private String reasoning_content; // 新增：思维链内容
        }
        
        @Getter
        @Setter
        public static class ContentFilterResults {
            private FilterResult hate;
            private FilterResult self_harm;
            private FilterResult sexual;
            private FilterResult violence;
            private FilterResult jailbreak;
            private FilterResult profanity;
            
            @Getter
            @Setter
            public static class FilterResult {
                private boolean filtered;
                private boolean detected;
            }
        }
    }
    
    @Getter
    @Setter
    public static class Usage {
        private int prompt_tokens;
        private int completion_tokens;
        private int total_tokens;
        private TokenDetails prompt_tokens_details;
        private TokenDetails completion_tokens_details;
        
        @Getter
        @Setter
        public static class TokenDetails {
            private int audio_tokens;
            private int cached_tokens;
            private int cache_creation_input_tokens;
            private int cache_read_input_tokens;
            private int reasoning_tokens;
            private int accepted_prediction_tokens;
            private int rejected_prediction_tokens;
        }
    }
    
    @Getter
    @Setter
    public static class SlaMetrics {
        private long ttft_ms;
        private long ts_us;
    }
    
    /**
     * 创建默认的流式响应实例
     */
    public static OpenAiStreamResponse createDefault(String model, String content, String finishReason) {
        return createDefaultWithReasoning(model, content, null, finishReason);
    }
    
    /**
     * 创建支持思维链的流式响应实例
     */
    public static OpenAiStreamResponse createDefaultWithReasoning(String model, String content, String reasoningContent, String finishReason) {
        OpenAiStreamResponse response = new OpenAiStreamResponse();
        response.setId(UUID.randomUUID().toString().replace("-", ""));
        response.setObject("chat.completion.chunk");
        response.setCreated(System.currentTimeMillis() / 1000);
        response.setModel(model);
        response.setSystem_fingerprint("");
        
        // 创建Choice
        Choice choice = new Choice();
        choice.setIndex(0);
        choice.setFinish_reason(finishReason);
        
        // 创建Delta
        Choice.Delta delta = new Choice.Delta();
        delta.setContent(content);
        delta.setRole("assistant");
        // 确保即使reasoningContent为null也正确处理
        delta.setReasoning_content(reasoningContent != null ? reasoningContent : "");
        choice.setDelta(delta);
        
        // 创建ContentFilterResults
        Choice.ContentFilterResults filterResults = new Choice.ContentFilterResults();
        filterResults.setHate(createFilterResult(false));
        filterResults.setSelf_harm(createFilterResult(false));
        filterResults.setSexual(createFilterResult(false));
        filterResults.setViolence(createFilterResult(false));
        filterResults.setJailbreak(createFilterResult(false));
        filterResults.setProfanity(createFilterResult(false));
        choice.setContent_filter_results(filterResults);
        
        response.setChoices(List.of(choice));
        
        // 创建Usage，严格按照DeepSeek V3格式
        OpenAiStreamResponse.Usage usage = new OpenAiStreamResponse.Usage();
        usage.setPrompt_tokens(68);
        usage.setCompletion_tokens(1);
        usage.setTotal_tokens(69);
        
        OpenAiStreamResponse.Usage.TokenDetails promptDetails = new OpenAiStreamResponse.Usage.TokenDetails();
        promptDetails.setAudio_tokens(0);
        promptDetails.setCached_tokens(0);
        promptDetails.setCache_creation_input_tokens(0);
        promptDetails.setCache_read_input_tokens(0);
        usage.setPrompt_tokens_details(promptDetails);
        
        OpenAiStreamResponse.Usage.TokenDetails completionDetails = new OpenAiStreamResponse.Usage.TokenDetails();
        // 正确计算reasoning_tokens，即使reasoningContent为空也要处理
        int reasoningTokens = 0;
        if (reasoningContent != null && !reasoningContent.isEmpty()) {
            reasoningTokens = reasoningContent.length() / 4; // 简单估算
        }
        completionDetails.setAudio_tokens(0);
        completionDetails.setReasoning_tokens(reasoningTokens);
        completionDetails.setAccepted_prediction_tokens(0);
        completionDetails.setRejected_prediction_tokens(0);
        usage.setCompletion_tokens_details(completionDetails);
        
        response.setUsage(usage);
        
        // 创建SlaMetrics
        SlaMetrics slaMetrics = new SlaMetrics();
        slaMetrics.setTtft_ms(749);
        slaMetrics.setTs_us(System.currentTimeMillis() * 1000);
        response.setSla_metrics(slaMetrics);
        
        return response;
    }
    
    private static Choice.ContentFilterResults.FilterResult createFilterResult(boolean filtered) {
        Choice.ContentFilterResults.FilterResult result = new Choice.ContentFilterResults.FilterResult();
        result.setFiltered(filtered);
        result.setDetected(false);
        return result;
    }
}