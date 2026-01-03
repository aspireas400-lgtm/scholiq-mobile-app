package com.scholiq.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class Salary {
    private String name;
    private String month;
    private int amount;

    public Salary(String name, String month, int amount) {
        this.name = name;
        this.month = month;
        this.amount = amount;
    }
}
