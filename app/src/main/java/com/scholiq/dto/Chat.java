package com.scholiq.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class Chat {
    private Long id;

    private String avatar;
    private String schoolId;
    private String fromName;
    private String fromEmail;
    private String toName;
    private String toEmail;
    private Date creationDateTime;

}

