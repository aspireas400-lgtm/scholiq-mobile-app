package com.scholiq.dto;


import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class Religion {
    private Long id;
    private String name;
    private String schoolId;
    private List<Caste> castes = new ArrayList<>();


    private Date creationDateTime;
    // Getters and Setters
}