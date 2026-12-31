package com.tacautac.seance.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Order : avant le gestionnaire de Spring. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GestionErreurs {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail introuvable(RessourceIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail roleInsuffisant(AccessDeniedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Votre rôle ne permet pas cette action");
    }

    @ExceptionHandler(DecodeException.class)
    public ProblemDetail reponseIllisible(DecodeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Réponse illisible d'un autre service");
    }

    @ExceptionHandler({ServiceIndisponibleException.class, FeignException.class})
    public ProblemDetail indisponible(RuntimeException e) {
        String message = e instanceof ServiceIndisponibleException ? e.getMessage() : "Un autre service est indisponible";
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
