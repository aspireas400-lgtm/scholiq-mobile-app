package com.scholiq.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class Route {
    private Long id;
    private Long vehicleId;
    private String routeName;
    private String routeType; //origin //destination //middle
    private String latitude;
    private String longitude;
    private String amount;
    private String schoolId;
    private String session;
    private List<RoutePerson> person;
    private Date creationDateTime;
    // Getters and setters
    private String createdBy;
    private String updatedBy;
}
