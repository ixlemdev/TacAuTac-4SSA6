package com.tacautac.seance.exception;

import feign.codec.DecodeException;

/** L'autre service ne répond pas : arrêté, absent d'Eureka, trop lent, ou circuit ouvert. */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String service, Throwable cause) {
        super(service + " est indisponible, réessayez plus tard", cause);
    }

    /** Le 404 et le JSON illisible sont de vraies réponses du service : on les garde. Le reste est une panne. */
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
