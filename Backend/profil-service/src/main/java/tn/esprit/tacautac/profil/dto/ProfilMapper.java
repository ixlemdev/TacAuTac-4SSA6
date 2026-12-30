package tn.esprit.tacautac.profil.dto;

import tn.esprit.tacautac.profil.entity.Etablissement;
import tn.esprit.tacautac.profil.entity.Groupe;
import tn.esprit.tacautac.profil.entity.Profil;

public final class ProfilMapper {

    private ProfilMapper() {
    }

    public static ProfilResponse toResponse(Profil p) {
        return new ProfilResponse(p.getId(), p.getNom(), p.getPrenom(), p.getEmail(), p.getRole(),
                p.getLangueCible(), p.getNiveauCible(), p.getNiveauActuel(), p.getCertificationVisee(),
                p.isConsentementVocal(), p.getDateConsentement());
    }

    public static MembreResponse toMembre(Profil p) {
        return new MembreResponse(p.getId(), p.getNom(), p.getPrenom(), p.getNiveauCible(), p.getNiveauActuel());
    }

    public static EtablissementResponse toResponse(Etablissement e) {
        return new EtablissementResponse(e.getId(), e.getNom(), e.getVille());
    }

    public static GroupeResponse toResponse(Groupe g) {
        return new GroupeResponse(g.getId(), g.getNom(), g.getLangue(), g.getNiveau(), g.getFormateurId(),
                g.getEtablissement().getId(), g.getMembres().size());
    }
}
