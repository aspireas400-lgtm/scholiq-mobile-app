package com.scholiq.utils;

import java.io.Serializable;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class BusinessResponse implements Serializable {
    private Integer code;
    private String status;
    private Object response;
    private Exception exception;

    public BusinessResponse buildErrorResponse(String responseDescription, String errorDetails,

                                               String errorCause){
   /*     this.setCode(Constants.RESPONSE_CODE_500);
        this.setStatus(Constants.FAILED);
        ResponseStatus responseStat = new ResponseStatus();
        responseStat.setResponseCode(Constants.FAILURE_RESPONSE_CODE_001);
        responseStat.setResponseDesc(responseDescription);
        ExceptionDetails details = new ExceptionDetails();
        details.setErrCode((env!=null) ? getErrorCode(env, errorCause) :
                String.valueOf(Constants.RESPONSE_CODE_502));
        details.setErrorDetails(errorDetails);
        this.setResponse(errorDetails);
        responseStat.setExceptionDetails(details);
        this.setResponseStatus(responseStat);*/
        return this;
    }
}
