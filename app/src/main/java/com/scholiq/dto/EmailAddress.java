package com.scholiq.dto;

import java.io.Serializable;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Data
public class EmailAddress implements Serializable {
    private String id;
    private String name;
    private String email;
    private String role;
}
