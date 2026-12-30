package com.tacautac.contenu.config;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;
import com.tacautac.contenu.repository.SujetRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Sujets de départ, insérés au premier démarrage (base vide), pour que MS3 et MS4 soient testables. */
@Configuration
public class DonneesDemo {

    /** Compte formateur1 du realm Keycloak de test. */
    private static final String FORMATEUR = "f0f0f0f0-0001-4000-8000-000000000101";

    @Bean
    CommandLineRunner chargerSujets(SujetRepository sujets) {
        return args -> {
            if (sujets.count() > 0) {
                return;
            }
            sujets.save(sujet("Le télétravail", Langue.FR, NiveauCecrl.B2, TypeTache.MONOLOGUE_SUIVI, "DELF",
                    "Présentez les avantages et les inconvénients du télétravail.", 60,
                    "Le télétravail convient-il à tous les métiers ?",
                    "Comment garder le lien avec ses collègues ?"));
            sujets.save(sujet("Les réseaux sociaux", Langue.FR, NiveauCecrl.B2, TypeTache.DEBAT, "DELF",
                    "Les réseaux sociaux rapprochent-ils vraiment les gens ? Donnez votre avis.", 60,
                    "Pouvez-vous donner un exemple personnel ?",
                    "Faut-il limiter leur usage chez les adolescents ?"));
            Sujet vacances = sujet("Mes dernières vacances", Langue.FR, NiveauCecrl.B1, TypeTache.ENTRETIEN_DIRIGE,
                    null, "Racontez vos dernières vacances.", 45);
            vacances.archiver();
            sujets.save(vacances);
            sujets.save(sujet("Climate change", Langue.EN, NiveauCecrl.C1, TypeTache.EXPOSE, "IELTS",
                    "Explain how cities can adapt to climate change.", 60,
                    "Which measure should come first, and why?"));
        };
    }

    private static Sujet sujet(String titre, Langue langue, NiveauCecrl niveau, TypeTache type, String certification,
                               String consigne, int tempsParoleSec, String... relances) {
        Sujet sujet = new Sujet(FORMATEUR);
        sujet.modifier(titre, langue, niveau, type, certification, consigne, null, null, tempsParoleSec);
        for (int i = 0; i < relances.length; i++) {
            sujet.ajouterRelance(relances[i], i + 1);
        }
        return sujet;
    }
}
