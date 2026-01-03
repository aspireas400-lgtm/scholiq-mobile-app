package com.scholiq.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@Setter
@Getter
public class DailyTask implements Serializable {
    private String id;
    private String type;
    private String title;
    private String subject;
    private String message;
    private Long schoolId;
    private String session;
    private byte[] docs;
    private String doc;
    private Long staffId;
    private String staffName;
    private String className;
    private String section;
    private Date createdDate;
    private Date updatedAt;
}
