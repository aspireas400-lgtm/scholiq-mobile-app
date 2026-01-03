package com.scholiq.dto.exam;

import java.time.LocalDateTime;
import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class Subject {
    private String name;
    private int maxMarks;
    private int minMarks;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private String roomNo;
    private Date creationDateTime;
    // No-args constructor
    private String selectedSubject;

    private String startDate;
    private String endDate;
    // Getters and Setters
}
