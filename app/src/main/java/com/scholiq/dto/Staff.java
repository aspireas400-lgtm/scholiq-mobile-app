package com.scholiq.dto;

import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class Staff {
    private Long id;

    private String name;
    private String post;
    private String phone;
    private String email;
    private String role;
    private Date dateOfBirth;
    private String cAddress1;
    private String cAddress2;
    private String cCity;
    private String pAddress1;
    private String pAddress2;
    private String pCity;
    private String mobile1;
    private String mobile2;
    private String gender;
    private String qualification;
    private String expertIn;
    private String father;
    private String mother;
    private String married;
    private String spouseName;
    private Date joiningDate;
    private String aadharNo;
    private String monthSalary;
    //Bank Details
    private String bankAccountNumber;
    private String bankIfsc;
    private String bankAccountName;

    private Long routeId;
    private Long vehicleId;


    private byte[] photo;

    private byte[] identificationDocuments;  //Adhaar

    private byte[] educationalCertificate;  //Highest

    private byte[] professionalQualifications; //tet

    private byte[] experienceCertificates;  //previous employee

    private byte[] bankAccount;   //passbook or check

    private byte[] previousEmployer;
    private String loginId;
    private String password;
    private Long userId;
    private Long imageRefId;
    private Date creationDateTime;


    private String session;  // Added session year
    private Long createdUserId;
    private Long schoolId;
    private String upiId;


    private boolean selected;
    private String attendanceStatus;
}
