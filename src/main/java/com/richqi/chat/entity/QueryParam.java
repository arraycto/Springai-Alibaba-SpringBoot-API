package com.richqi.chat.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class QueryParam {
    @JsonProperty("category")
    private String category;
    
    @JsonProperty("title")
    private String title;
    
    @JsonProperty("subject")
    private String subject;
    
    @JsonProperty("sector")
    private String sector;
    
    @JsonProperty("comment")
    private String comment;
}