package com.scholiq.dto;

import java.util.Date;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class Role {
    private Long id;
    private String name;
    private String schoolId;
    private Date creationDateTime;

}