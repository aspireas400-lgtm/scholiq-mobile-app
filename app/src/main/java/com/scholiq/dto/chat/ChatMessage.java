package com.scholiq.dto.chat;

import java.io.Serializable;

import lombok.Data;
import lombok.Setter;

@Data
@Setter
public class ChatMessage implements Serializable {

    private String id; // MongoDB uses String/ObjectId as primary key
    private String text;
    private String senderId;
    private String receiverId;
    // Store timestamp as String instead of LocalDateTime for better Gson compatibility
    private String timestamp;
    private ChatUser sender; // New: Full sender object
    private ChatUser receiver; // New: Full receiver object
    private FileData fileData;
    private String isGroupChat;
    // Constructors


    public FileData getFileData() {
        return fileData;
    }

    public void setFileData(FileData fileData) {
        this.fileData = fileData;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public ChatUser getSender() {
        return sender;
    }

    public void setSender(ChatUser sender) {
        this.sender = sender;
    }

    public ChatUser getReceiver() {
        return receiver;
    }

    public void setReceiver(ChatUser receiver) {
        this.receiver = receiver;
    }

    public String getIsGroupChat() {
        return isGroupChat;
    }

    public void setIsGroupChat(String isGroupChat) {
        this.isGroupChat = isGroupChat;
    }
}
