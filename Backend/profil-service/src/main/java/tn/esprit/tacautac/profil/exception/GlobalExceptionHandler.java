package tn.esprit.tacautac.profil.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.esprit.tacautac.profil.dto.Erreur;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<Erreur> introuvable(RessourceIntrouvableException ex, HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), req);
    }

    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<Erreur> conflit(ConflitException ex, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage(), req);
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ResponseEntity<Erreur> accesRefuse(AccesRefuseException ex, HttpServletRequest req) {
        return reponse(HttpStatus.FORBIDDEN, ex.getMessage(), req);
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<Erreur> invalide(RequeteInvalideException ex, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage(), req);
    }

    @ExceptionHandler(NonAuthentifieException.class)
    public ResponseEntity<Erreur> nonAuthentifie(NonAuthentifieException ex, HttpServletRequest req) {
        return reponse(HttpStatus.UNAUTHORIZED, ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Erreur> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return reponse(HttpStatus.BAD_REQUEST, message, req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Erreur> illisible(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, "Corps de requête illisible ou valeur d'énumération inconnue", req);
    }

    private ResponseEntity<Erreur> reponse(HttpStatus status, String message, HttpServletRequest req) {
        Erreur erreur = new Erreur(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message,
                req.getRequestURI());
        return ResponseEntity.status(status).body(erreur);
    }
}
