package com.aiagent.dto;

public class MessageDTO {
    
    private Long id;
    private String content;
    private Boolean isUser;
    private String createdAt;
    
    public MessageDTO() {
    }
    
    public MessageDTO(Long id, String content, Boolean isUser, String createdAt) {
        this.id = id;
        this.content = content;
        this.isUser = isUser;
        this.createdAt = createdAt;
    }
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getContent() {
        return content;
    }
    
    public void setContent(String content) {
        this.content = content;
    }
    
    public Boolean getIsUser() {
        return isUser;
    }
    
    public void setIsUser(Boolean isUser) {
        this.isUser = isUser;
    }
    
    public String getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
