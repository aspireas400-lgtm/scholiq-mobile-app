package com.scholiq.dto;


import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class TimeTable {
    private Long id;
    private String className;
    private String section;
    private String teacher;
    private Long teacherId;
    private String day;
    private String subject;
    private String periods;  // This is a distinct overall period for the timetable
    private Long schoolId;
    private String createdBy;
    private String updatedBy;
    private String session;
    private String today;
    private String task;
    private TimeDetails timeFrom;
    private TimeDetails timeTo;
    private Date creationDateTime;
}

