package com.tacautac.contenu.securite;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** 401 et 403 de Spring Security au format ProblemDetail, comme les autres erreurs. */
@Component
public class ErreursSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper json;

    public ErreursSecurite(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest requete, HttpServletResponse reponse, AuthenticationException e)
            throws IOException {
        reponse.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        ecrire(requete, reponse, HttpStatus.UNAUTHORIZED, "Jeton absent ou invalide");
    }

    @Override
    public void handle(HttpServletRequest requete, HttpServletResponse reponse, AccessDeniedException e)
            throws IOException {
        ecrire(requete, reponse, HttpStatus.FORBIDDEN, "Votre rôle ne permet pas cette action");
    }

    private void ecrire(HttpServletRequest requete, HttpServletResponse reponse, HttpStatus statut, String detail)
            throws IOException {
        ProblemDetail corps = ProblemDetail.forStatusAndDetail(statut, detail);
        corps.setInstance(URI.create(requete.getRequestURI()));
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(reponse.getOutputStream(), corps);
    }
}
