package com.tacautac.seance.exception;

import feign.codec.DecodeException;

public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String service, Throwable cause) {
        super(service + " est indisponible, réessayez plus tard", cause);
    }

    /** Un 404 ou un JSON illisible n'est pas une panne. */
    public static RuntimeException depuis(String service, Throwable cause) {
        if (cause instanceof RessourceIntrouvableException introuvable) {
            return introuvable;
        }
        if (cause instanceof DecodeException illisible) {
            return illisible;
        }
        return new ServiceIndisponibleException(service, cause);
    }
}
