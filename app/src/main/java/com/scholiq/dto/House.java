package com.scholiq.dto;

import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class House {
    private Long id;
    private String name;
    private String color;
    private String description;
    private String schoolId;


    private Date creationDateTime;
}