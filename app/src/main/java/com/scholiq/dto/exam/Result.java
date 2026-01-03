package com.scholiq.dto.exam;


import java.util.Date;

import lombok.Data;

@Data
public class Result {
    private Long id;
    private String subject;
    private String minMarks;
    private String maxMarks;
    private String obtainedMarks;
    private String theory;
    private String total;
    private String practical;
    private String grade;
    private Long schoolId;
    private String session;
    private String className;
    private String section;
    private Long studentId;
    private String studentName;
    private String admissionNo;
    private String updatedBy;
    private String rollNumber;
    private String name;  // New field added to store exam name
    private Date creationDateTime;
    // Getters and Setters
}
