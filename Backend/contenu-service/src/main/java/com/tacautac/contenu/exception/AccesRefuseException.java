package com.tacautac.contenu.exception;

/** L'utilisateur a le bon rôle, mais il n'est pas l'auteur de la ressource. */
public class AccesRefuseException extends RuntimeException {

    public AccesRefuseException(String message) {
        super(message);
    }
}
