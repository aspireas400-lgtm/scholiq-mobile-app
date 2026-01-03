package com.scholiq.dto;


import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;
@Data
public class Notification implements Serializable {
    private Long schoolId;
    private String session;
    private String createDateTime;
    private String title;
    private String message;
    private String type; // e.g., all, student, staff
    private String createdBy;
    private String className;
    private String section;
    private String eventStartDate;
    private String eventEndDate;
    private boolean isHalfDay;
    private LocalDateTime creationDateTime;
    // Getters and Setters
}
