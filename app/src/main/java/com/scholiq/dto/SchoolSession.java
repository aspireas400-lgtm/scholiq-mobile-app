package com.scholiq.dto;

import java.util.Date;

import lombok.Data;

@Data
public class SchoolSession {
    private Long id;

    private String schoolId;

    private String name;

    private Date creationDateTime;
}
