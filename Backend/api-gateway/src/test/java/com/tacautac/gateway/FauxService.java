package com.tacautac.gateway;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Joue le role de notification-service : repond avec l'en-tete Authorization qu'il a recu. */
final class FauxService {

    static final List<String> APPELS = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVEUR = demarrer();

    private FauxService() {
    }

    static void declarer(DynamicPropertyRegistry registre) {
        registre.add("spring.cloud.discovery.client.simple.instances.notification-service[0].uri",
                () -> "http://localhost:" + SERVEUR.getAddress().getPort());
    }

    private static HttpServer demarrer() {
        try {
            HttpServer serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            serveur.createContext("/", echange -> {
                APPELS.add(echange.getRequestURI().toString());
                String jeton = echange.getRequestHeaders().getFirst("Authorization");
                byte[] corps = (jeton == null ? "sans jeton" : jeton).getBytes();
                echange.sendResponseHeaders(200, corps.length);
                echange.getResponseBody().write(corps);
                echange.close();
            });
            serveur.start();
            return serveur;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
