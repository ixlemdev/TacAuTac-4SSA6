package com.tacautac.seance.exception;

/** L'autre service a répondu 404 : le profil ou le sujet demandé n'existe pas. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
