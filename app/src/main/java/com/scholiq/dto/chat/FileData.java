package com.scholiq.dto.chat;

import java.io.Serializable;

import lombok.Data;

@Data
public  class FileData implements Serializable {
    private String name;
    private String type;
    private long size;
    private String data; // Base64-encoded file data

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
