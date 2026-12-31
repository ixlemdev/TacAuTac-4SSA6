package com.tacautac.notification.exception;

public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String service, Throwable cause) {
        super(service + " est indisponible", cause);
    }
}
