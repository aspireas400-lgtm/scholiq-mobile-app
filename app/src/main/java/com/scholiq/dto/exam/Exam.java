package com.scholiq.dto.exam;


import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Data
@Setter
@Getter
public class Exam {

    private Long id;

    private String name;

    private String type; // e.g., Written, Oral, Practical

    private String className;
    private String section;
    private List<Subject> subjects; // List of Subject objects

    private LocalDateTime startDateTime;

    private LocalDateTime endDateTime;

    private int duration; // in minutes

    private String examHall; // Storing the exam halls as a comma-separated string
    private Long schoolId;
    private String session;
    private Date creationDateTime;
    private String startDate;
    private String endDate;

    private LocalDateTime stDateTime;
    private LocalDateTime edDateTime;
    private String creationTypeBy; ///mobile or web   --> M or W
    // No-args constructor
    public Exam() {
    }


    public Exam(String name, String type, String className, String section, String startDate, String endDate) {
        this.name = name;
        this.type = type;
        this.className = className;
        this.section = section;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    // Getters and Setters
}

