package com.tacautac.notification.client;

import com.tacautac.notification.dto.GroupeDto;
import com.tacautac.notification.dto.ProfilDto;
import com.tacautac.notification.exception.RessourceIntrouvableException;
import com.tacautac.notification.exception.ServiceIndisponibleException;
import java.util.List;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Signale la panne, l'appelant réessaiera (e-mail en attente, ou retries Kafka puis DLT). */
@Component
public class ProfilClientFallback implements FallbackFactory<ProfilClient> {

    @Override
    public ProfilClient create(Throwable cause) {
        return new ProfilClient() {
            @Override
            public ProfilDto trouverProfil(String id) {
                throw traduire(cause);
            }

            @Override
            public List<GroupeDto> groupesDuMembre(String membreId) {
                throw traduire(cause);
            }
        };
    }

    private static RuntimeException traduire(Throwable cause) {
        return cause instanceof RessourceIntrouvableException introuvable
                ? introuvable
                : new ServiceIndisponibleException("profil-service", cause);
    }
}
