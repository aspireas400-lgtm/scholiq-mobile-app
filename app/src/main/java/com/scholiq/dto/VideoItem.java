package com.scholiq.dto;

import lombok.Data;

@Data
public class VideoItem {
    private String title;
    private String videoId; // YouTube video ID

    public VideoItem(String title, String videoId) {
        this.title = title;
        this.videoId = videoId;
    }

    public String getTitle() {
        return title;
    }

    public String getVideoId() {
        return videoId;
    }
}
