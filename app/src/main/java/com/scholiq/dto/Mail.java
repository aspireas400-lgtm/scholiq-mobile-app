package com.scholiq.dto;

import lombok.Data;

@Data
public class Mail {
    private String sender;
    private String subject;
    private String snippet;

    public Mail(String sender, String subject, String snippet) {
        this.sender = sender;
        this.subject = subject;
        this.snippet = snippet;
    }

    public String getSender() {
        return sender;
    }

    public String getSubject() {
        return subject;
    }

    public String getSnippet() {
        return snippet;
    }
}