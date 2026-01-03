package com.scholiq.dto.transport;


import java.io.Serializable;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PickupAuthorization implements Serializable {
    private String id;

    // Student details
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String className;
    private String section;
    private String classTeacher;

    // Parent details
    private Long parentId;
    private String fatherName;
    private String motherName;
    private String guardianName;
    private String parentContactNumber;

    // Authorized person details
    private String authorizedPersonName;
    private String relationship;
    private String contactNumber;
    private String idProofType;
    private String idProofNumber;

    // Authorization validity
    private Boolean isOneTime;
    private Date validFrom;
    private Date validUntil;

    private byte[] photo;

    // Status and audit fields
    private Boolean active = true;
    private Date createdAt;
    private String createdBy;
    private Date modifiedAt;
    private Long schoolId;
    private String session;

    private String modifiedBy;
}