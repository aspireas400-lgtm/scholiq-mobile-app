package com.scholiq.dto;


import java.time.LocalDate;
import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class Enquiry {
    private Long id;
    private String name;
    private String studentClass;
    private LocalDate dob;
    private String parentsName;
    private String phoneNumber;
    private String address;
    private String contactPerson;
    private String enquiryStatus;
    private LocalDate enquiryDate;

    //schooldata
    private String schoolGrpId;
    private String schoolId;
    private String userId;
    private String sessionId;
    private Date creationDateTime;

    // Getters and Setters
    // Constructor(s)
    // toString()
}
