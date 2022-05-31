package dk.bpas.wfmarchive.service

import org.springframework.http.HttpStatus

/**
 */
public class RestAPIException extends RuntimeException {

    protected HttpStatus httpStatus;

    protected String details;

    public RestAPIException(String message, String details, HttpStatus httpStatus) {
        this(message, details, httpStatus, null);
    }

    public RestAPIException(String message, String details, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.details = details;
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getDetails() {
        return details;
    }
}