package com.scholiq.dto;

import java.math.BigDecimal;
import java.util.Date;

import lombok.Data;

@Data
public class StaffSalary {
    private Long id;

    private String name;
    private Long staffId;
    private String month;
    private BigDecimal deductions;
    private BigDecimal netSalary;
    private BigDecimal basicSalary;
    private BigDecimal totalSubmission;
    private String paymentMode;
    private String transactionId;
    private String comment;
    private String department;
    private String amountInWords;
    private BigDecimal monthlySalary;
    private String bankAccountNumber;
    private String bankIfsc;
    private String bankAccountName;
    private String session;
    private Long schoolId;
    private String createdBy;
    private String updatedBy;
    private String upiId;
    private Date creationDateTime;
    private String uploadedFileData;
     private byte[] uploadedFile;
}