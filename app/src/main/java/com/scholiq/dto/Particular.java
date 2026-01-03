package com.scholiq.dto;

import java.util.Date;

import lombok.Data;

@Data
public class Particular {
    private Long id;
    private String name;
    private String value;
    private Long schoolId;  // Assuming this is a Long
    private String mode;  // Mode of payment or schedule
    private boolean january;
    private boolean february;
    private boolean march;
    private boolean april;
    private boolean may;
    private boolean june;
    private boolean july;
    private boolean august;
    private boolean september;
    private boolean october;
    private boolean november;
    private boolean december;
    private String session;  // The academic session, e.g., "2024-2025"
    // Assuming this is a string; if it's a numeric value, you can use a numeric type

    private Date creationDateTime;
}