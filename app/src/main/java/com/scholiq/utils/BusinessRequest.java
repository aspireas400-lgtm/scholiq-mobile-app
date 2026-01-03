package com.scholiq.utils;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor
@AllArgsConstructor
@Data
@ToString
@Getter
@Setter
public class BusinessRequest implements Serializable {

    /**
     *
     */
    static final long serialVersionUID = 1L;

    private String userId;
    private Object request;
    private String uri;
}
