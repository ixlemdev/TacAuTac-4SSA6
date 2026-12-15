package tn.esprit.oralup.profil.dto;

import tn.esprit.oralup.profil.enums.Langue;
import tn.esprit.oralup.profil.enums.NiveauCECRL;

/**
 * Reponse legere renvoyee aux autres microservices (appels OpenFeign) :
 * seance-service, examen-service, progression-service, notification-service.
 */
public record ProfilResumeResponse(
        Long id,
        String email,
        Langue langueCible,
        NiveauCECRL niveauActuel,
        NiveauCECRL niveauCible,
        String certificationVisee,
        boolean consentementVocal) {
}
