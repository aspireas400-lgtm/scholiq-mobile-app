package com.scholiq.dto.conference;


import android.os.Build;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoomInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private Long schoolId;
    private String name;
    private String description;
    private String session;
    private String className;
    private String section;
    private LocalDateTime scheduledStartTime;
    private LocalDateTime scheduledEndTime;
    private boolean active;
    private LocalDateTime createdAt;
    private String createdBy;
    private boolean recurring;
    private List<String> recurringDays;
    private LocalDate recurringEndDate;
    private String seriesId;

    // Constructor for non-recurring meetings
    public RoomInfo(Long schoolId, String name, String description, String session,
                    String className, String section, LocalDateTime scheduledStartTime,
                    LocalDateTime scheduledEndTime, boolean active, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.schoolId = schoolId;
        this.name = name;
        this.description = description;
        this.session = session;
        this.className = className;
        this.section = section;
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledEndTime;
        this.active = active;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            this.createdAt = LocalDateTime.now();
        }
        this.createdBy = createdBy;
        this.recurring = false;
    }

    // Constructor for recurring meetings
    public RoomInfo(Long schoolId, String name, String description, String session,
                    String className, String section, LocalDateTime scheduledStartTime,
                    LocalDateTime scheduledEndTime, boolean active, String createdBy, boolean recurring,
                    List<String> recurringDays, LocalDate recurringEndDate, String seriesId) {
        this.id = UUID.randomUUID().toString();
        this.schoolId = schoolId;
        this.name = name;
        this.description = description;
        this.session = session;
        this.className = className;
        this.section = section;
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledEndTime;
        this.active = active;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            this.createdAt = LocalDateTime.now();
        }
        this.createdBy = createdBy;
        this.recurring = recurring;
        this.recurringDays = recurringDays;
        this.recurringEndDate = recurringEndDate;
        this.seriesId = seriesId;
    }
}
