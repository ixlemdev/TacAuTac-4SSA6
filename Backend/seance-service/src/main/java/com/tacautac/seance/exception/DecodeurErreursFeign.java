package com.tacautac.seance.exception;

import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

/** Appelé par Feign quand un autre service répond une erreur : le 404 devient une exception métier. */
@Component
public class DecodeurErreursFeign implements ErrorDecoder {

    private final ErrorDecoder parDefaut = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methode, Response reponse) {
        if (reponse.status() == 404) {
            // methode vaut par exemple "ProfilClient#trouverProfil(String)"
            String objet = methode.startsWith("ProfilClient") ? "Profil" : "Sujet";
            String url = reponse.request().url();
            return new RessourceIntrouvableException(objet + " introuvable : " + url.substring(url.lastIndexOf('/') + 1));
        }
        return parDefaut.decode(methode, reponse);
    }
}
