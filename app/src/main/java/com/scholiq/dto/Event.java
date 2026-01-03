package com.scholiq.dto;

import java.time.LocalDateTime;
import java.util.Date;

import lombok.Data;

@Data
public class Event {
    private Long id;
    private String schoolId;
    private String title;
    private LocalDateTime start;
    private LocalDateTime end;
    private boolean allDay;

    private Date creationDateTime;
    private String date; // Format: "dd/MM/yyyy"

    public Event(String title, String date) {
        this.title = title;
        this.date = date;
    }

    public String getTitle() {
        return title;
    }

    public String getDate() {
        return date;
    }
}