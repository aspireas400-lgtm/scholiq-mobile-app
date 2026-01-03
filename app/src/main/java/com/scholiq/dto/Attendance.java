package com.scholiq.dto;

import java.io.Serializable;
import java.util.Date;

import lombok.Data;

@Data
public class Attendance implements Serializable {
    private Long id;
    private Long staffId;
    private Date date;
    private String dateStr;
    private String status; // "Present", "Absent", "Late", "Half Day"
    private String comment;
    private Long schoolId;
    private String type;
    private Long studentId;
    private String userId;
    private String name;
    private Date creationDateTime;
    private Long LeaveId;
    private String session;
    private String createdBy;
    private String updatedBy;
    private String className;
    private String section;
    private String rollNumber;
}
