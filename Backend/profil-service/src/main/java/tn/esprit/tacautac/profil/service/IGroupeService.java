package tn.esprit.tacautac.profil.service;

import tn.esprit.tacautac.profil.dto.*;

import java.util.List;

public interface IGroupeService {

    EtablissementResponse creerEtablissement(EtablissementRequest requete);

    List<EtablissementResponse> listerEtablissements();

    List<GroupeResponse> groupesEtablissement(Long etablissementId);

    GroupeResponse creerGroupe(GroupeRequest requete);

    List<GroupeResponse> rechercher(String formateurId, String membreId);

    List<MembreResponse> membres(Long groupeId);

    GroupeResponse ajouterMembre(Long groupeId, AjoutMembreRequest requete);

    void retirerMembre(Long groupeId, String profilId);
}
