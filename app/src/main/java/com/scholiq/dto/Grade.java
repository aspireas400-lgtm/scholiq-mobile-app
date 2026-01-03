package com.scholiq.dto;


import java.util.Date;

import lombok.Data;

@Data
public class Grade {

    private Long id;
    private String name;
    private Long schoolId;
    // Add session field
    private String session;
    private Date creationDateTime;
    private String createdBy;
    private String updatedBy;

}

