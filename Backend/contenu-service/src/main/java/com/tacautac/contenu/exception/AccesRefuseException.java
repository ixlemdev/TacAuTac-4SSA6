package com.tacautac.contenu.exception;

/** Bon rôle, mais pas l'auteur. */
public class AccesRefuseException extends RuntimeException {

    public AccesRefuseException(String message) {
        super(message);
    }
}
