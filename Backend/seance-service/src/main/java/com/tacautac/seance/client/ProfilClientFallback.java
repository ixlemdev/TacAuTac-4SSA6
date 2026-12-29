package com.tacautac.seance.client;

import com.tacautac.seance.exception.ServiceIndisponibleException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Plan B si l'appel à profil-service échoue : refus, aucune voix sans consentement vérifié. */
@Component
public class ProfilClientFallback implements FallbackFactory<ProfilClient> {

    @Override
    public ProfilClient create(Throwable cause) {
        return id -> {
            throw ServiceIndisponibleException.depuis("profil-service", cause);
        };
    }
}
