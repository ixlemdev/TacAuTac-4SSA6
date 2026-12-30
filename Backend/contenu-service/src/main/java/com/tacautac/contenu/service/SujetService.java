package com.tacautac.contenu.service;

import com.tacautac.contenu.dto.RelanceRequest;
import com.tacautac.contenu.dto.SujetArchiveEvent;
import com.tacautac.contenu.dto.SujetCreeEvent;
import com.tacautac.contenu.dto.SujetDto;
import com.tacautac.contenu.dto.SujetRequest;
import com.tacautac.contenu.dto.SujetResumeDto;
import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;
import com.tacautac.contenu.exception.RessourceIntrouvableException;
import com.tacautac.contenu.repository.SujetRepository;
import com.tacautac.contenu.securite.Utilisateur;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SujetService {

    private final SujetRepository sujets;
    private final ApplicationEventPublisher evenements;

    public SujetService(SujetRepository sujets, ApplicationEventPublisher evenements) {
        this.sujets = sujets;
        this.evenements = evenements;
    }

    @Transactional(readOnly = true)
    public Page<SujetResumeDto> rechercher(Langue langue, NiveauCecrl niveau, TypeTache type, String certification,
                                           int page, int taille) {
        return sujets.rechercher(langue, niveau, type, nettoyer(certification), PageRequest.of(page, taille))
                .map(SujetResumeDto::depuis);
    }

    /** Un sujet archivé reste lisible : d'anciennes séances y font référence. */
    @Transactional(readOnly = true)
    public SujetDto consulter(Long id) {
        return SujetDto.depuis(trouver(id));
    }

    @Transactional(readOnly = true)
    public SujetDto tirer(Langue langue, NiveauCecrl niveau, String certification) {
        List<Long> ids = sujets.idsPourTirage(langue, niveau, nettoyer(certification));
        if (ids.isEmpty()) {
            throw new RessourceIntrouvableException("Aucun sujet actif pour ces critères");
        }
        return consulter(ids.get(ThreadLocalRandom.current().nextInt(ids.size())));
    }

    @Transactional
    public SujetDto creer(SujetRequest demande, Utilisateur auteur) {
        Sujet sujet = new Sujet(auteur.id());
        appliquer(sujet, demande);
        SujetDto cree = SujetDto.depuis(sujets.save(sujet));
        evenements.publishEvent(new SujetCreeEvent(cree.id(), cree.titre(), cree.langue(), cree.niveau(),
                cree.typeTache(), cree.certification(), cree.formateurId()));
        return cree;
    }

    @Transactional
    public SujetDto modifier(Long id, SujetRequest demande, Utilisateur utilisateur) {
        Sujet sujet = trouver(id);
        utilisateur.verifierAuteurOuAdmin(sujet.getFormateurId());
        appliquer(sujet, demande);
        return SujetDto.depuis(sujets.saveAndFlush(sujet));
    }

    @Transactional
    public void archiver(Long id, Utilisateur utilisateur) {
        Sujet sujet = trouver(id);
        utilisateur.verifierAuteurOuAdmin(sujet.getFormateurId());
        if (sujet.isActif()) {
            sujet.archiver();
            evenements.publishEvent(new SujetArchiveEvent(id, sujet.getTitre(), sujet.getFormateurId()));
        }
    }

    private Sujet trouver(Long id) {
        return sujets.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Sujet introuvable : " + id));
    }

    /** Remplace tous les champs et toutes les relances. */
    private static void appliquer(Sujet sujet, SujetRequest d) {
        sujet.modifier(d.titre().trim(), d.langue(), d.niveau(), d.typeTache(), nettoyer(d.certification()),
                d.consigne().trim(), nettoyer(d.documentDeclencheur()), d.tempsPreparationSec(), d.tempsParoleSec());
        sujet.retirerRelances();
        int position = 1;
        for (RelanceRequest relance : d.relances() == null ? List.<RelanceRequest>of() : d.relances()) {
            sujet.ajouterRelance(relance.texte().trim(), relance.ordre() != null ? relance.ordre() : position);
            position++;
        }
    }

    private static String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
