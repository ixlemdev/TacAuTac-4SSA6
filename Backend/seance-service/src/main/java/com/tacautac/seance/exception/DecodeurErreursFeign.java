package com.tacautac.seance.exception;

import com.tacautac.seance.config.FeignConfig;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.stereotype.Component;

/** Appelé par Feign quand un autre service répond une erreur : le 404 devient une exception métier. */
@Component
public class DecodeurErreursFeign implements ErrorDecoder {

    private final ErrorDecoder parDefaut = new ErrorDecoder.Default();
    private final OAuth2AuthorizedClientService jetons;

    public DecodeurErreursFeign(OAuth2AuthorizedClientService jetons) {
        this.jetons = jetons;
    }

    @Override
    public Exception decode(String methode, Response reponse) {
        if (reponse.status() == 404) {
            // methode vaut par exemple "ProfilClient#trouverProfil(String)"
            String objet = methode.startsWith("ProfilClient") ? "Profil" : "Sujet";
            String url = reponse.request().url();
            return new RessourceIntrouvableException(objet + " introuvable : " + url.substring(url.lastIndexOf('/') + 1));
        }
        if (reponse.status() == 401) {
            // Keycloak a redemarre avec de nouvelles cles : l'ancien jeton ne vaut plus rien, le prochain appel en demande un neuf
            jetons.removeAuthorizedClient("keycloak", FeignConfig.SERVICE);
        }
        return parDefaut.decode(methode, reponse);
    }
}
