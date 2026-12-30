package com.tacautac.notification.exception;

/** L'autre service a répondu 404 : ce n'est pas une panne, il est inutile de réessayer. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
