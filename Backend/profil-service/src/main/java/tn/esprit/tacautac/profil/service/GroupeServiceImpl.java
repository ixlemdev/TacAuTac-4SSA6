package tn.esprit.tacautac.profil.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tacautac.profil.dto.*;
import tn.esprit.tacautac.profil.entity.Etablissement;
import tn.esprit.tacautac.profil.entity.Groupe;
import tn.esprit.tacautac.profil.entity.Profil;
import tn.esprit.tacautac.profil.entity.RoleMetier;
import tn.esprit.tacautac.profil.exception.AccesRefuseException;
import tn.esprit.tacautac.profil.exception.ConflitException;
import tn.esprit.tacautac.profil.exception.RequeteInvalideException;
import tn.esprit.tacautac.profil.exception.RessourceIntrouvableException;
import tn.esprit.tacautac.profil.repository.EtablissementRepository;
import tn.esprit.tacautac.profil.repository.GroupeRepository;
import tn.esprit.tacautac.profil.repository.ProfilRepository;
import tn.esprit.tacautac.profil.securite.UtilisateurCourant;
import tn.esprit.tacautac.profil.securite.UtilisateurCourantProvider;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class GroupeServiceImpl implements IGroupeService {

    private final GroupeRepository groupeRepository;
    private final EtablissementRepository etablissementRepository;
    private final ProfilRepository profilRepository;
    private final UtilisateurCourantProvider utilisateurs;

    @Override
    public EtablissementResponse creerEtablissement(EtablissementRequest requete) {
        exiger(utilisateurs.courant().estAdmin());
        Etablissement e = Etablissement.builder().nom(requete.nom()).ville(requete.ville()).build();
        return ProfilMapper.toResponse(etablissementRepository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EtablissementResponse> listerEtablissements() {
        UtilisateurCourant u = utilisateurs.courant();
        exiger(u.estAdmin() || u.estFormateur());
        return etablissementRepository.findAll().stream().map(ProfilMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupeResponse> groupesEtablissement(Long etablissementId) {
        UtilisateurCourant u = utilisateurs.courant();
        exiger(u.estAdmin() || u.estFormateur());
        if (!etablissementRepository.existsById(etablissementId)) {
            throw new RessourceIntrouvableException("Établissement introuvable : " + etablissementId);
        }
        return groupeRepository.findByEtablissementId(etablissementId).stream()
                .map(ProfilMapper::toResponse).toList();
    }

    @Override
    public GroupeResponse creerGroupe(GroupeRequest requete) {
        exiger(utilisateurs.courant().estAdmin());
        Etablissement etablissement = etablissementRepository.findById(requete.etablissementId())
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Établissement introuvable : " + requete.etablissementId()));
        Profil formateur = profilRepository.findById(requete.formateurId())
                .filter(p -> p.getRole() == RoleMetier.FORMATEUR)
                .orElseThrow(() -> new RequeteInvalideException(
                        "formateurId ne désigne pas un profil FORMATEUR : " + requete.formateurId()));
        Groupe groupe = Groupe.builder()
                .nom(requete.nom())
                .langue(requete.langue())
                .niveau(requete.niveau())
                .formateurId(formateur.getId())
                .etablissement(etablissement)
                .build();
        return ProfilMapper.toResponse(groupeRepository.save(groupe));
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupeResponse> rechercher(String formateurId, String membreId) {
        UtilisateurCourant u = utilisateurs.courant();
        boolean parFormateur = formateurId != null && !formateurId.isBlank();
        boolean parMembre = membreId != null && !membreId.isBlank();
        // Un apprenant peut voir ses propres groupes ("Mes groupes") : membreId = son id
        boolean apprenantSesGroupes = parMembre && u.id().equals(membreId);
        exiger(u.estAdmin() || u.estFormateur() || u.estService() || apprenantSesGroupes);
        List<Groupe> groupes;
        if (parFormateur && parMembre) {
            groupes = groupeRepository.findByFormateurIdAndMembres_Id(formateurId, membreId);
        } else if (parFormateur) {
            groupes = groupeRepository.findByFormateurId(formateurId);
        } else if (parMembre) {
            groupes = groupeRepository.findByMembres_Id(membreId);
        } else {
            throw new RequeteInvalideException("Indiquez formateurId, membreId ou les deux");
        }
        return groupes.stream().map(ProfilMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembreResponse> membres(Long groupeId) {
        Groupe groupe = trouver(groupeId);
        UtilisateurCourant u = utilisateurs.courant();
        exiger(u.estAdmin() || u.estService() || estFormateurDuGroupe(u, groupe));
        return groupe.getMembres().stream().map(ProfilMapper::toMembre).toList();
    }

    @Override
    public GroupeResponse ajouterMembre(Long groupeId, AjoutMembreRequest requete) {
        Groupe groupe = trouver(groupeId);
        UtilisateurCourant u = utilisateurs.courant();
        exiger(u.estAdmin() || estFormateurDuGroupe(u, groupe));
        Profil apprenant = profilRepository.findById(requete.profilId())
                .orElseThrow(() -> new RessourceIntrouvableException("Profil introuvable : " + requete.profilId()));
        if (apprenant.getRole() != RoleMetier.APPRENANT) {
            throw new RequeteInvalideException("Seul un profil APPRENANT peut être ajouté à un groupe");
        }
        if (groupe.contient(apprenant.getId())) {
            throw new ConflitException("Cet apprenant est déjà membre du groupe");
        }
        groupe.ajouterMembre(apprenant);
        return ProfilMapper.toResponse(groupe);
    }

    @Override
    public void retirerMembre(Long groupeId, String profilId) {
        Groupe groupe = trouver(groupeId);
        UtilisateurCourant u = utilisateurs.courant();
        exiger(u.estAdmin() || estFormateurDuGroupe(u, groupe));
        if (!groupe.retirerMembre(profilId)) {
            throw new RessourceIntrouvableException("Ce profil n'est pas membre du groupe : " + profilId);
        }
    }

    private Groupe trouver(Long id) {
        return groupeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Groupe introuvable : " + id));
    }

    private boolean estFormateurDuGroupe(UtilisateurCourant u, Groupe groupe) {
        return u.estFormateur() && u.id().equals(groupe.getFormateurId());
    }

    private void exiger(boolean autorise) {
        if (!autorise) {
            throw new AccesRefuseException("Accès refusé");
        }
    }
}
