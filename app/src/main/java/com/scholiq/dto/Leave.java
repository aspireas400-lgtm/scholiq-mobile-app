package com.scholiq.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class Leave implements Serializable {
    private Long id;
    private String name;
    private String leaveDuration; // Full Day or Half Day
    private String halfDayType; // First Half or Second Half, applicable only if leaveDuration is Half Day
    private Long loginId;
    private String leaveType;
    private LocalDate fromDate;
    private LocalDate toDate;
    private String reason;
    private String status;
    private Long schoolId;
    private String role;
    private String fromDateStr;
    private String toDateStr;
    private String session;
    private Date creationDateTime;
    private String rollNo;
    private String admissionNo;
    private String className;
    private String section;
}
