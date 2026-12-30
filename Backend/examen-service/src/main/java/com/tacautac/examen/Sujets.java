package com.tacautac.examen;

import com.tacautac.examen.enums.Langue;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;

@Service
class Sujets {
    private final Catalogue catalogue;
    private final Profils profils;
    private final CircuitBreakerFactory<?,?> circuits;

    Sujets(Catalogue catalogue, Profils profils, CircuitBreakerFactory<?,?> circuits) {
        this.catalogue=catalogue;
        this.profils=profils;
        this.circuits=circuits;
    }

    @Value("${examen.sujets-demo:}")
    private List<Long> sujetsDemo;

    // MS2 actuel ne propose que la consultation individuelle.
    private Map<String,Object> choisir(String code, Langue langue, Examens.Demande demande, String bearer) {
        if (sujetsDemo.isEmpty()) return catalogue.tirer(langue,demande.niveauVise(),code,bearer);
        var ids = new ArrayList<>(sujetsDemo);
        Collections.shuffle(ids);
        for (Long id : ids) {
            try {
                var candidat = catalogue.lire(id,bearer);
                if (Boolean.TRUE.equals(candidat.get("actif")) && langue.name().equals(candidat.get("langue"))
                    && demande.niveauVise().name().equals(candidat.get("niveau"))) return candidat;
            } catch (feign.FeignException.NotFound absent) {
                // Le sujet suivant peut être disponible.
            }
        }
        throw new ResponseStatusException(NOT_FOUND,"Aucun sujet actif pour ce niveau");
    }

    record Tirage(String certification, Langue langue, long id, Map<String,Object> sujet) {}

    Tirage tirer(Jwt jwt, Examens.Demande demande) {
        String bearer = "Bearer "+jwt.getTokenValue();
        boolean sansCode = demande.certification()==null || demande.certification().isBlank();
        var profil = sansCode || demande.langue()==null
            ? circuits.create("profil").run(() -> profils.lire(jwt.getSubject(),bearer),
                ex -> { throw new ResponseStatusException(SERVICE_UNAVAILABLE,"Profil indisponible"); })
            : null;
        Examens.verifier(!(sansCode || demande.langue()==null) || profil!=null,SERVICE_UNAVAILABLE,"Profil indisponible");
        String code = sansCode ? profil.certificationVisee() : demande.certification().trim();
        Langue langue = demande.langue()==null ? profil.langueCible() : demande.langue();
        Examens.verifier(code!=null && !code.isBlank() && langue!=null,BAD_REQUEST,"Profil incomplet");
        var sujet = circuits.create("contenu").run(
            () -> choisir(code,langue,demande,bearer),
            ex -> {
                if (ex instanceof ResponseStatusException erreur) throw erreur;
                if (ex instanceof feign.FeignException.NotFound)
                    throw new ResponseStatusException(NOT_FOUND,"Aucun sujet disponible");
                throw new ResponseStatusException(SERVICE_UNAVAILABLE,"Catalogue indisponible");
            });
        if (sujet==null || !(sujet.get("id") instanceof Number id) || id.longValue()<=0)
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,"Sujet invalide");
        return new Tirage(code,langue,id.longValue(),sujet);
    }
}
