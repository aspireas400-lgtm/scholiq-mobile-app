package com.scholiq.dto;


import java.util.Date;

import lombok.Data;

@Data
public class Period {
    private Long id;
    private String name;
    private Long schoolId;
    private Date creationDateTime;
}
