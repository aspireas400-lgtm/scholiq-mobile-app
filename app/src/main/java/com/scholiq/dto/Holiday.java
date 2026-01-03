package com.scholiq.dto;

import java.time.LocalDateTime;
import java.util.Date;

import lombok.Data;

@Data
public class Holiday {
    private Long id;
    private String schoolId;
    private String title;
    private LocalDateTime start;
    private LocalDateTime end;
    private boolean allDay;

    private Date creationDateTime;
}