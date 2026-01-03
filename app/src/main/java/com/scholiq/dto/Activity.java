package com.scholiq.dto;

import java.io.Serializable;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class Activity implements Serializable {
    private String className;
    private String section;
    private String dateTime;
    private String teacherId;
    private String teacherName;
    private String schoolId;
    private String session;
    private String message;
    private String image;

    // Constructor
    public Activity(String className, String section, String dateTime,
                    String teacherId, String teacherName, String schoolId, String session, String message, String image) {
        this.className = className;
        this.section = section;
        this.dateTime = dateTime;
        this.teacherId = teacherId;
        this.teacherName = teacherName;
        this.schoolId = schoolId;
        this.session = session;
        this.message = message;
        this.image = image;
    }

    // Getters and setters
    // (Optional: Depending on your access strategy, generate getters and setters)
}

