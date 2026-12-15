package tn.esprit.tacautac.profil.service;

import tn.esprit.tacautac.profil.dto.*;

public interface IProfilService {

    ProfilResponse creer(ProfilCreationRequest requete);

    ProfilResponse moi();

    ProfilResponse consulter(String id);

    ProfilResponse modifier(String id, ProfilModificationRequest requete);

    ProfilResponse changerConsentement(String id, ConsentementRequest requete);

    /** Appelé par le consommateur Kafka niveau.estime.maj (pièce 3). */
    void mettreAJourNiveau(NiveauEstimeEvent evenement);
}
