package com.scholiq.dto;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lombok.Data;

@Data
public class Section {
    private Long id;
    private String name;
    private List<Subject> subjects = new ArrayList<>();
    private Date creationDateTime;
    private String createdBy;
    private String updatedBy;
    private String session;
}
