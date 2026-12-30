package com.tacautac.notification.exception;

/** Un autre service ne répond pas (panne, délai dépassé ou circuit ouvert). */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String service, Throwable cause) {
        super(service + " est indisponible", cause);
    }
}
