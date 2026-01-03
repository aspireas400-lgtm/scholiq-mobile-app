package com.scholiq.dto;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class Vehicle {
    private Long id;
    private String regNumber;
    private String vehicleType;
    private String vehicleName;
    private String vehicleEngineNumber;
    private String vehicleChasesNumber;
    private String pollutionCertificate;
    private LocalDate pollutionCertificateRenewalDate;
    private String vehicleStatus;
    private String fitnessCertificateRenewalDate;
    private String noOfSeats;
    private String vehicleDriverName;
    private String vehicleDriverMobile;
    private String vehicleDriverAddress;
    private String otherInfo;
    private List<Route> routes;
    private Date creationDateTime;
    // Getters and setters
}
