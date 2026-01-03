package com.scholiq.dto;

import java.io.Serializable;
import java.util.Date;

import lombok.Data;

@Data
public class Student implements Serializable {
    // Primary Key
    private Long id;
    private String className; // Not present in initialState
    private String section; // Not present in initialState
    // Basic Information
    private String admissionNo;
    private String studentName;
    private Date dob;
    private Date dateOfAdmission; // Not present in initialState
    private String gender;
    private String category; // Matches initialState
    private String feeCategory;
    private String rollNo;
    private String bloodGroup;
    private String house;
    private String role = "Student";
    private String aadharNumber;

    // Mobile Information
    private String mobileNo; // Matches initialState
    private String fatherMobile; // Not present in initialState
    private String motherMobile; // Not present in initialState

    // Additional Identifiers
    private String srNo; // Matches initialState
    private String pen; // Matches initialState
    private String uniqueIdType; // Matches initialState
    private String uniqueId; // Matches initialState

    // Student Status
    private String status; // Matches initialState
    private String newOld; // Matches initialState

    // Address Information
    private String address;
    private String city; // Not present in initialState
    private String state;
    private String district;
    private String pinCode;
    private String guardianAddress; // Matches initialState
    private String periodOfResidence; // Matches initialState

    // Family Information
    private String fatherName;
    private String motherName;
    private String fatherEmail;
    private String motherEmail;
    private String localGuardianName;
    private String guardianMobileNo;
    private String relationWithStudent;
    private String fatherOccupation;

    // Religious & Caste Information
    private String religion;
    private String casteName;

    // Previous School Information
    private String lastSchoolName;
    private String withdrawalFileNumber; // Matches initialState
    private String scholarRegisterNumber; // Matches initialState

    // Bank Information
    private String accountHolderName;
    private String branchName;
    private String accountNumber;
    private String ifscCode;

    // Financial Information
    private String securityAmount;
    private String lastDueAmount;

    // Additional Information
    private String otherInformation;
    private String email; // Not present in initialState

    // Route Information
    private Long routeId;
    private Long vehicleId;
    private String routeForTransport; // Matches initialState

    // Document Attachments

    private byte[] studentPhoto;

    private byte[] fatherPhoto;

    private byte[] motherPhoto;

    private byte[] aadhaarCard; // Not present in initialState

    private byte[] previousSchoolCertificate; // Not present in initialState

    private byte[] birthCertificate; // Not present in initialState

    private byte[] transferCertificate; // Not present in initialState

    private byte[] previousSchoolRecords; // Not present in initialState

    private byte[] bankAccount; // Not present in initialState

    private byte[] casteCertificate; // Not present in initialState

    private byte[] migrationCertificate; // Not present in initialState

    private byte[] parentCertificate; // Not present in initialState

    private byte[] incomeCertificate; // Not present in initialState

    // Login Credentials
    private String loginId; // Not present in initialState
    private String password; // Not present in initialState
    private Long userId; // Not present in initialState

    // Metadata
    private Date creationDateTime;


    private String session;  // Added session year
    private Long createdUserId;
    private Long schoolId;
    private String classTeacherId;
    private String classTeacher;

    private boolean selected;
    private String attendanceStatus;

}
