package com.scholiq.dto;

import java.util.Date;

import lombok.Data;

@Data
public class School {

    private Long id;
    private String udiseCode;
    private String name;
    private String email;
    private String phone;
    private String address;
    private String city;
    private String state;
    private String district;
    private String pincode;
    private String schoolGroup;
    private String ruralUrban;

    private byte[] image;

    private byte[] logo;
    private String loginId;
    private String password;
    private String role = "Super Admin";
    private Long userId;
    private Long imageRefId;
    private Date creationDateTime;
    private String session;  // Added session year
}
