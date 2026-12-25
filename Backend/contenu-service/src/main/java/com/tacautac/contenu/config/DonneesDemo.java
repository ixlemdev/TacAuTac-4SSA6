package com.tacautac.contenu.config;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;
import com.tacautac.contenu.repository.SujetRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DonneesDemo {

    @Bean
    CommandLineRunner chargerSujets(SujetRepository sujets) {
        return args -> {
            if (sujets.count() > 0) {
                return;
            }
            sujets.save(new Sujet("Le télétravail", Langue.FR, TypeTache.MONOLOGUE_SUIVI, NiveauCecrl.B2,
                    "Présentez les avantages et les inconvénients du télétravail.", 60, true));
            sujets.save(new Sujet("Les réseaux sociaux", Langue.FR, TypeTache.DEBAT, NiveauCecrl.B2,
                    "Les réseaux sociaux rapprochent-ils vraiment les gens ? Donnez votre avis.", 60, true));
            sujets.save(new Sujet("Mes dernières vacances", Langue.FR, TypeTache.ENTRETIEN_DIRIGE, NiveauCecrl.B1,
                    "Racontez vos dernières vacances.", 45, false));
            sujets.save(new Sujet("Climate change", Langue.EN, TypeTache.EXPOSE, NiveauCecrl.C1,
                    "Explain how cities can adapt to climate change.", 60, true));
        };
    }
}