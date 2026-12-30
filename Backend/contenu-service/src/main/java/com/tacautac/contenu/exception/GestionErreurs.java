package com.tacautac.contenu.exception;

import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Toutes les erreurs sortent au format ProblemDetail (RFC 7807). La classe mère traite les erreurs de Spring MVC. */
@RestControllerAdvice
public class GestionErreurs extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GestionErreurs.class);

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail introuvable(RessourceIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ProblemDetail accesRefuse(AccesRefuseException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ProblemDetail requeteInvalide(RequeteInvalideException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Fichier H2 inaccessible. */
    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class})
    public ProblemDetail baseIndisponible(RuntimeException e) {
        LOG.error("Base de données indisponible", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Catalogue indisponible, réessayez");
    }

    /** Ajoute le détail par champ : {"erreurs":{"titre":"ne doit pas être vide"}}. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders enTetes, HttpStatusCode statut, WebRequest requete) {
        Map<String, String> erreurs = new TreeMap<>();
        for (FieldError erreur : e.getBindingResult().getFieldErrors()) {
            erreurs.putIfAbsent(erreur.getField(), erreur.getDefaultMessage());
        }
        ProblemDetail corps = e.getBody();
        corps.setDetail("Champs invalides : " + String.join(", ", erreurs.keySet()));
        corps.setProperty("erreurs", erreurs);
        return handleExceptionInternal(e, corps, enTetes, statut, requete);
    }
}
