package com.scholiq.dto;

import java.io.Serializable;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class CalendarHolidayEvent implements Serializable {
    private Long id;
    private String schoolId;
    private String title;
    private Date start;
    private Date end;
    private boolean allDay;
    private String session;
    private Date creationDateTime;
    private String createdBy;
    private String updatedBy;
    private String type;
    private String date; // Format: "dd/MM/yyyy"
}
