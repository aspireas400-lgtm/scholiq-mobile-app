package com.scholiq.dto.chat;

import java.io.Serializable;
import java.util.List;

import lombok.Data;

@Data
public class GroupMessage implements Serializable {
    private String id;
    private String text;
    private String groupId;
    private String groupName;
    private ChatUser sender;
    private List<String> receiverIds;
    private List<ChatUser> receiverMembers;
    private boolean isGroupMessage;
    private String timestamp;
    private FileData fileData;

    public List<ChatUser> getReceiverMembers() {
        return receiverMembers;
    }

    public void setReceiverMembers(List<ChatUser> receiverMembers) {
        this.receiverMembers = receiverMembers;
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

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public ChatUser getSender() {
        return sender;
    }

    public void setSender(ChatUser sender) {
        this.sender = sender;
    }

    public List<String> getReceiverIds() {
        return receiverIds;
    }

    public void setReceiverIds(List<String> receiverIds) {
        this.receiverIds = receiverIds;
    }

    public boolean isGroupMessage() {
        return isGroupMessage;
    }

    public void setGroupMessage(boolean groupMessage) {
        isGroupMessage = groupMessage;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public FileData getFileData() {
        return fileData;
    }

    public void setFileData(FileData fileData) {
        this.fileData = fileData;
    }
}