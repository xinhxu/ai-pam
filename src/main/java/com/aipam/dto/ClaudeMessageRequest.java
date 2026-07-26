package com.aipam.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class ClaudeMessageRequest {

    private String model;

    @JsonProperty("max_tokens")
    private int maxTokens;

    private List<Message> messages;

    @Data
    @Builder
    public static class Message {
        private String role;  // "user"
        private String content;
    }
}
