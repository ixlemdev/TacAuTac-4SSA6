package com.tacautac.seance.client;

import com.tacautac.seance.dto.GroupeDto;
import com.tacautac.seance.dto.ProfilDto;
import com.tacautac.seance.exception.ServiceIndisponibleException;
import java.util.List;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Plan B si l'appel à profil-service échoue : refus, aucune voix sans consentement ni groupe vérifiés. */
@Component
public class ProfilClientFallback implements FallbackFactory<ProfilClient> {

    @Override
    public ProfilClient create(Throwable cause) {
        return new ProfilClient() {
            @Override
            public ProfilDto trouverProfil(String id) {
                throw ServiceIndisponibleException.depuis("profil-service", cause);
            }

            @Override
            public List<GroupeDto> groupesCommuns(String formateurId, String membreId) {
                throw ServiceIndisponibleException.depuis("profil-service", cause);
            }
        };
    }
}
