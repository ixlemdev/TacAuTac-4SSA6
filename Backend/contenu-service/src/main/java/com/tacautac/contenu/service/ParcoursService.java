package com.tacautac.contenu.service;

import com.tacautac.contenu.dto.ExerciceDto;
import com.tacautac.contenu.dto.ExerciceRequest;
import com.tacautac.contenu.dto.ModuleDto;
import com.tacautac.contenu.dto.ModuleRequest;
import com.tacautac.contenu.dto.ParcoursDto;
import com.tacautac.contenu.dto.ParcoursRequest;
import com.tacautac.contenu.dto.ParcoursResumeDto;
import com.tacautac.contenu.entity.Critere;
import com.tacautac.contenu.entity.Exercice;
import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.ModuleParcours;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Parcours;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.exception.RequeteInvalideException;
import com.tacautac.contenu.exception.RessourceIntrouvableException;
import com.tacautac.contenu.repository.ExerciceRepository;
import com.tacautac.contenu.repository.ModuleParcoursRepository;
import com.tacautac.contenu.repository.ParcoursRepository;
import com.tacautac.contenu.repository.SujetRepository;
import com.tacautac.contenu.securite.Utilisateur;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Parcours, modules et exercices : un seul ensemble, dont l'auteur est celui du parcours. */
@Service
public class ParcoursService {

    private final ParcoursRepository parcoursRepository;
    private final ModuleParcoursRepository modules;
    private final ExerciceRepository exercices;
    private final SujetRepository sujets;

    public ParcoursService(ParcoursRepository parcoursRepository, ModuleParcoursRepository modules,
                           ExerciceRepository exercices, SujetRepository sujets) {
        this.parcoursRepository = parcoursRepository;
        this.modules = modules;
        this.exercices = exercices;
        this.sujets = sujets;
    }

    @Transactional
    public ParcoursDto creer(ParcoursRequest demande, Utilisateur auteur) {
        return ParcoursDto.depuis(parcoursRepository.save(new Parcours(demande.titre().trim(), demande.langue(),
                demande.niveauCible(), auteur.id())));
    }

    @Transactional(readOnly = true)
    public List<ParcoursResumeDto> lister(Langue langue, NiveauCecrl niveauCible) {
        return parcoursRepository.rechercher(langue, niveauCible).stream().map(ParcoursResumeDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public ParcoursDto consulter(Long id) {
        return ParcoursDto.depuis(trouver(id));
    }

    @Transactional
    public ParcoursDto modifier(Long id, ParcoursRequest demande, Utilisateur utilisateur) {
        Parcours parcours = trouver(id);
        utilisateur.verifierAuteurOuAdmin(parcours.getFormateurId());
        parcours.modifier(demande.titre().trim(), demande.langue(), demande.niveauCible());
        return ParcoursDto.depuis(parcours);
    }

    /** Supprime aussi ses modules et leurs exercices. Les sujets restent. */
    @Transactional
    public void supprimer(Long id, Utilisateur utilisateur) {
        Parcours parcours = trouver(id);
        utilisateur.verifierAuteurOuAdmin(parcours.getFormateurId());
        parcoursRepository.delete(parcours);
    }

    @Transactional(readOnly = true)
    public ModuleDto consulterModule(Long id) {
        return ModuleDto.depuis(trouverModule(id));
    }

    @Transactional
    public ModuleDto modifierModule(Long id, ModuleRequest demande, Utilisateur utilisateur) {
        ModuleParcours module = trouverModule(id);
        utilisateur.verifierAuteurOuAdmin(module.getParcours().getFormateurId());
        module.modifier(demande.titre().trim(), demande.ordre());
        return ModuleDto.depuis(module);
    }

    @Transactional
    public void supprimerModule(Long id, Utilisateur utilisateur) {
        ModuleParcours module = trouverModule(id);
        utilisateur.verifierAuteurOuAdmin(module.getParcours().getFormateurId());
        module.getParcours().getModules().remove(module);
    }

    @Transactional(readOnly = true)
    public ExerciceDto consulterExercice(Long id) {
        return ExerciceDto.depuis(trouverExercice(id));
    }

    @Transactional
    public ExerciceDto modifierExercice(Long id, ExerciceRequest demande, Utilisateur utilisateur) {
        Exercice exercice = trouverExercice(id);
        utilisateur.verifierAuteurOuAdmin(exercice.getModule().getParcours().getFormateurId());
        // un exercice peut garder son sujet, même archivé depuis
        Sujet sujet = exercice.getSujet().getId().equals(demande.sujetId())
                ? exercice.getSujet() : trouverSujetActif(demande.sujetId());
        exercice.modifier(sujet, demande.titre().trim(), demande.critereCible(), demande.ordre());
        return ExerciceDto.depuis(exercice);
    }

    @Transactional
    public void supprimerExercice(Long id, Utilisateur utilisateur) {
        Exercice exercice = trouverExercice(id);
        utilisateur.verifierAuteurOuAdmin(exercice.getModule().getParcours().getFormateurId());
        exercice.getModule().getExercices().remove(exercice);
    }

    @Transactional
    public ModuleDto ajouterModule(Long parcoursId, ModuleRequest demande, Utilisateur utilisateur) {
        Parcours parcours = trouver(parcoursId);
        utilisateur.verifierAuteur(parcours.getFormateurId());
        ModuleParcours module = parcours.ajouterModule(demande.titre().trim(), demande.ordre());
        return ModuleDto.depuis(modules.save(module));
    }

    @Transactional
    public ExerciceDto ajouterExercice(Long moduleId, ExerciceRequest demande, Utilisateur utilisateur) {
        ModuleParcours module = trouverModule(moduleId);
        utilisateur.verifierAuteur(module.getParcours().getFormateurId());
        Exercice exercice = module.ajouterExercice(trouverSujetActif(demande.sujetId()), demande.titre().trim(),
                demande.critereCible(), demande.ordre());
        return ExerciceDto.depuis(exercices.save(exercice));
    }

    @Transactional(readOnly = true)
    public List<ExerciceDto> recommander(Critere critere, NiveauCecrl niveau) {
        return exercices.recommandes(critere, niveau).stream().map(ExerciceDto::depuis).toList();
    }

    private Parcours trouver(Long id) {
        return parcoursRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Parcours introuvable : " + id));
    }

    private ModuleParcours trouverModule(Long id) {
        return modules.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Module introuvable : " + id));
    }

    private Exercice trouverExercice(Long id) {
        return exercices.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Exercice introuvable : " + id));
    }

    private Sujet trouverSujetActif(Long id) {
        Sujet sujet = sujets.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Sujet introuvable : " + id));
        if (!sujet.isActif()) {
            throw new RequeteInvalideException("Sujet archivé : " + id);
        }
        return sujet;
    }
}
