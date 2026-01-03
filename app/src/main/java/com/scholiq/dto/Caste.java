package com.scholiq.dto;

import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class Caste {
    private Long id;
    private String name;
    private Date creationDateTime;
}