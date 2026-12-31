package tn.esprit.tacautac.profil.service;

import tn.esprit.tacautac.profil.entity.RoleMetier;
import tn.esprit.tacautac.profil.dto.*;

import java.util.List;

public interface IProfilService {

    ProfilResponse creer(ProfilCreationRequest requete);

    ProfilResponse moi();

    List<ProfilResponse> lister(RoleMetier role);

    ProfilResponse consulter(String id);

    ProfilResponse modifier(String id, ProfilModificationRequest requete);

    ProfilResponse changerConsentement(String id, ConsentementRequest requete);

    /** Appelé par NiveauEstimeConsumer. */
    void mettreAJourNiveau(NiveauEstimeEvent evenement);
}
