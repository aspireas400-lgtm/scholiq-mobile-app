package com.scholiq.dto;

import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class Gallery {
    private String id;
    private String type; // image/vedio
    private String title;
    private String description;
    private Long schoolId;
    private String session;
    private byte[] images;
    private String videoURL;
    private Date createdDate;
    private Date updatedAt;
}
