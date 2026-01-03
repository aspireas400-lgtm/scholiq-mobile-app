package com.scholiq.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.Map;

import lombok.Data;

@Data
public class FeeDeposit implements Serializable {

    private Long id;

    private String selectedFee;

    private String status;

    private String totalAmount;
    private String transportAmount;
    private String lateAmount;
    private String allTotalAmount;

    private String className;
    private String section;
    private String admissionNo;
    private String rollNo;
    private String feeTypeMode;  //upi,cheque,cash
    private String transactionId;
    private String remarks;

    private String studentName;
    private Long studentId;
    private String fatherName;
    private String motherName;
    private String gardiamName;

    private String stEmailAddress;
    private String fatherEmailAddress;
    private String motherEmailAddress;
    private String gardianEmailAddress;

    private String mobileNumber;
    private String fatherMobileNumber;
    private String motherMobileNumber;
    private String gardianMobileNumber;


    private String transportationTypeMode;
    private Map<String, String> feeAmounts;

    private Long schoolId;
    private String session;
    private Date creationDateTime;
    private String createdBy;
    private String updatedBy;

    private boolean January;
    private boolean February;
    private boolean March;
    private boolean April;
    private boolean May;
    private boolean June;
    private boolean July;
    private boolean August;
    private boolean September;
    private boolean October;
    private boolean November;
    private boolean December;

}
