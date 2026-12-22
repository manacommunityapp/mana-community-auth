package com.manacommunity.auth.exception;

import com.manacommunity.common.exception.ManaCommunityException;
import org.springframework.http.HttpStatus;

public class ServiceDegradedException extends ManaCommunityException {

    private final String subsystem;

    public ServiceDegradedException(String message) {
        this(message, "CORE", "SERVICE_DEGRADED");
    }

    public ServiceDegradedException(String message, Throwable cause) {
        this(message, "CORE", "SERVICE_DEGRADED", cause);
    }

    public ServiceDegradedException(String message, String subsystem, String errorCode) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE, errorCode);
        this.subsystem = subsystem;
    }

    public ServiceDegradedException(String message, String subsystem, String errorCode, Throwable cause) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE, errorCode, cause);
        this.subsystem = subsystem;
    }

    public String getSubsystem() {
        return subsystem;
    }
}
