package com.scholiq.dto;


import com.scholiq.utils.RoutePersonType;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class RoutePerson {

    private Long id;
    private Long stId;
    private RoutePersonType type;
    private String name;
    private Long routeId;
    private Long vehicleId;

}
