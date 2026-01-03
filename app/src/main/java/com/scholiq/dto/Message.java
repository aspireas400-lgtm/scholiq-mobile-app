package com.scholiq.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class Message {
    private Long id;
    private Long chatId;
    private String content;
    private String senderName;
    private String receiverName;
    private Date creationDateTime;
    private String schoolId;


    private boolean isSentByUser;

    public Message(String content, boolean isSentByUser) {
        this.content = content;
        this.isSentByUser = isSentByUser;
    }
}
