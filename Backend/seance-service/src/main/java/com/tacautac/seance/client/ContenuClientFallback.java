package com.tacautac.seance.client;

import com.tacautac.seance.exception.ServiceIndisponibleException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Pas de séance sans sujet. */
@Component
public class ContenuClientFallback implements FallbackFactory<ContenuClient> {

    @Override
    public ContenuClient create(Throwable cause) {
        return id -> {
            throw ServiceIndisponibleException.depuis("contenu-service", cause);
        };
    }
}
