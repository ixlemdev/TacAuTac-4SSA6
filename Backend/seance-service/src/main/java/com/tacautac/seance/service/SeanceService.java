package com.tacautac.seance.service;

import com.tacautac.seance.client.ContenuClient;
import com.tacautac.seance.client.ProfilClient;
import com.tacautac.seance.dto.CreationSeanceRequest;
import com.tacautac.seance.dto.ModificationSeanceRequest;
import com.tacautac.seance.dto.ProfilDto;
import com.tacautac.seance.dto.SeanceDetailDto;
import com.tacautac.seance.dto.SujetDto;
import com.tacautac.seance.entity.SeanceEntrainement;
import com.tacautac.seance.entity.StatutSeance;
import com.tacautac.seance.repository.EnregistrementRepository;
import com.tacautac.seance.repository.SeanceRepository;
import com.tacautac.seance.securite.Acces;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SeanceService {

    private final SeanceRepository seances;
    private final EnregistrementRepository enregistrements;
    private final EnregistrementService enregistrementService;
    private final ContenuClient contenuClient;
    private final ProfilClient profilClient;
    private final Acces acces;

    public SeanceService(SeanceRepository seances, EnregistrementRepository enregistrements,
                         EnregistrementService enregistrementService,
                         ContenuClient contenuClient, ProfilClient profilClient, Acces acces) {
        this.seances = seances;
        this.enregistrements = enregistrements;
        this.enregistrementService = enregistrementService;
        this.contenuClient = contenuClient;
        this.profilClient = profilClient;
        this.acces = acces;
    }

    public SeanceEntrainement demarrer(CreationSeanceRequest requete) {
        // l'apprenant est celui du jeton : impossible d'ouvrir une seance au nom d'un autre
        String apprenantId = acces.id();
        //date
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = requete.dateDebut() == null ? now : requete.dateDebut();
        refuserDateFuture(start);

        // profil demandé a profil-service (404 si inconnu)
        ProfilDto profil = profilClient.trouverProfil(apprenantId);
        if (!profil.consentementVocal()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "L'apprenant n'a pas donné son consentement vocal");
        }

        // sujet demandé a contenu-service (404 si inconnu)
        SujetDto sujet = contenuClient.trouverSujet(requete.sujetId());
        if (!sujet.actif()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce sujet n'est plus disponible");
        }

        //check seances en cours (no more than 1 seance per sujet)
        if (seances.existsByApprenantIdAndSujetIdAndStatut(apprenantId, sujet.id(), StatutSeance.EN_COURS)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une séance est déjà en cours sur ce sujet");
        }

        //enregistrer
        SeanceEntrainement seance = new SeanceEntrainement(apprenantId, sujet.id(), sujet.langue(), sujet.niveau(), StatutSeance.EN_COURS, start);
        if (requete.examenId() != null) {
            seance.rattacherExamen(requete.examenId());
        }
        return seances.save(seance);
    }

    /** Sans apprenantId : mes seances, ou toutes les seances pour un ADMIN. */
    public Page<SeanceEntrainement> historique(String apprenantId, Long sujetId, StatutSeance statut, int page, int taille) {
        String cible = apprenantId;
        if (cible == null && !acces.aRole("ADMIN")) {
            cible = acces.id();
        }
        if (cible != null) {
            acces.verifierLecture(cible);
        }
        return seances.rechercher(cible, sujetId, statut, PageRequest.of(page, taille));
    }

    public SeanceDetailDto detail(Long id) {
        SeanceEntrainement seance = trouver(id);
        acces.verifierLecture(seance.getApprenantId());
        ProfilDto profil = profilClient.trouverProfil(seance.getApprenantId());
        SujetDto sujet = contenuClient.trouverSujet(seance.getSujetId());
        return new SeanceDetailDto(seance, profil, sujet);
    }

    @Transactional
    public SeanceEntrainement modifier(Long id, ModificationSeanceRequest requete) {
        SeanceEntrainement seance = trouver(id);
        acces.verifierProprietaire(seance.getApprenantId());
        if (seance.getStatut() == StatutSeance.TERMINEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une séance terminée ne se modifie plus");
        }
        if (requete.statut() != null
                && (requete.statut() != StatutSeance.TERMINEE || seance.getStatut() == StatutSeance.EN_ANALYSE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Passage de " + seance.getStatut() + " à " + requete.statut() + " interdit");
        }
        if (requete.dateDebut() != null) {
            refuserDateFuture(requete.dateDebut());
            seance.changerDateDebut(requete.dateDebut());
        }
        if (requete.statut() == StatutSeance.TERMINEE) {
            seance.terminer();
        }
        return seances.save(seance);
    }

    /** Supprimer une séance supprime aussi ses enregistrements, ensemble ou pas du tout. */
    @Transactional
    public void supprimer(Long id) {
        SeanceEntrainement seance = trouver(id);
        acces.verifierProprietaire(seance.getApprenantId());
        enregistrements.findBySeance_IdOrderByDateDepotAsc(id)
                .forEach(enregistrement -> enregistrementService.supprimer(enregistrement.getId()));
        seances.delete(seance);
    }

    private SeanceEntrainement trouver(Long id) {
        return seances.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Séance introuvable : " + id));
    }

    private void refuserDateFuture(LocalDateTime date) {
        if (date.isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date de début est dans le futur");
        }
    }
}
