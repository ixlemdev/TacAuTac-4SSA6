package com.tacautac.notification.exception;

import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

/** Un 404 devient RessourceIntrouvableException, que le circuit breaker ne compte pas comme une panne. */
@Component
public class DecodeurErreursFeign implements ErrorDecoder {

    private final ErrorDecoder parDefaut = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methode, Response reponse) {
        if (reponse.status() == 404) {
            return new RessourceIntrouvableException("Introuvable : " + reponse.request().url());
        }
        return parDefaut.decode(methode, reponse);
    }
}
