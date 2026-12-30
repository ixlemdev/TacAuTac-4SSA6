package tn.esprit.tacautac.profil.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tacautac.profil.dto.*;
import tn.esprit.tacautac.profil.entity.Profil;
import tn.esprit.tacautac.profil.entity.RoleMetier;
import tn.esprit.tacautac.profil.exception.AccesRefuseException;
import tn.esprit.tacautac.profil.exception.ConflitException;
import tn.esprit.tacautac.profil.exception.RequeteInvalideException;
import tn.esprit.tacautac.profil.exception.RessourceIntrouvableException;
import tn.esprit.tacautac.profil.repository.ProfilRepository;
import tn.esprit.tacautac.profil.securite.UtilisateurCourant;
import tn.esprit.tacautac.profil.securite.UtilisateurCourantProvider;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ProfilServiceImpl implements IProfilService {

    private final ProfilRepository profilRepository;
    private final UtilisateurCourantProvider utilisateurs;

    @Override
    public ProfilResponse creer(ProfilCreationRequest requete) {
        UtilisateurCourant u = utilisateurs.courant();
        if (profilRepository.existsById(u.id())) {
            throw new ConflitException("Le profil existe déjà");
        }
        Profil profil = Profil.builder()
                .id(u.id())
                .nom(u.nom())
                .prenom(u.prenom())
                .email(u.email())
                .role(roleMetier(u))
                .langueCible(requete.langueCible())
                .niveauCible(requete.niveauCible())
                .certificationVisee(requete.certificationVisee())
                .consentementVocal(false)
                .build();
        return ProfilMapper.toResponse(profilRepository.save(profil));
    }

    @Override
    @Transactional(readOnly = true)
    public ProfilResponse moi() {
        return ProfilMapper.toResponse(trouver(utilisateurs.courant().id()));
    }

    /** Pour choisir un formateur ou un apprenant dans une liste, au lieu de taper son id. */
    @Override
    @Transactional(readOnly = true)
    public List<ProfilResponse> lister(RoleMetier role) {
        UtilisateurCourant u = utilisateurs.courant();
        if (!u.estFormateur() && !u.estAdmin()) {
            throw new AccesRefuseException("Accès refusé à la liste des profils");
        }
        List<Profil> profils = role == null ? profilRepository.findAll() : profilRepository.findByRole(role);
        return profils.stream().map(ProfilMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProfilResponse consulter(String id) {
        UtilisateurCourant u = utilisateurs.courant();
        boolean autorise = u.id().equals(id) || u.estFormateur() || u.estAdmin() || u.estService();
        if (!autorise) {
            throw new AccesRefuseException("Accès refusé à ce profil");
        }
        return ProfilMapper.toResponse(trouver(id));
    }

    @Override
    public ProfilResponse modifier(String id, ProfilModificationRequest requete) {
        verifierProprietaire(id);
        Profil profil = trouver(id);
        profil.setLangueCible(requete.langueCible());
        profil.setNiveauCible(requete.niveauCible());
        profil.setCertificationVisee(requete.certificationVisee());
        return ProfilMapper.toResponse(profil);
    }

    @Override
    public ProfilResponse changerConsentement(String id, ConsentementRequest requete) {
        verifierProprietaire(id);
        Profil profil = trouver(id);
        profil.setConsentementVocal(requete.consentementVocal());
        profil.setDateConsentement(LocalDateTime.now());
        return ProfilMapper.toResponse(profil);
    }

    @Override
    public void mettreAJourNiveau(NiveauEstimeEvent evenement) {
        profilRepository.findById(evenement.apprenantId()).ifPresentOrElse(profil -> {
            if (evenement.langue() == profil.getLangueCible()) {
                profil.setNiveauActuel(evenement.nouveauNiveau());
            } else {
                log.info("niveau.estime.maj ignoré : langue {} différente de la langue cible du profil {}",
                        evenement.langue(), profil.getId());
            }
        }, () -> log.warn("niveau.estime.maj ignoré : profil {} introuvable", evenement.apprenantId()));
    }

    private Profil trouver(String id) {
        return profilRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Profil introuvable : " + id));
    }

    private void verifierProprietaire(String id) {
        if (!utilisateurs.courant().id().equals(id)) {
            throw new AccesRefuseException("Seul le propriétaire peut modifier ce profil");
        }
    }

    private RoleMetier roleMetier(UtilisateurCourant u) {
        if (u.estAdmin()) return RoleMetier.ADMIN;
        if (u.estFormateur()) return RoleMetier.FORMATEUR;
        if (u.aRole(UtilisateurCourant.APPRENANT)) return RoleMetier.APPRENANT;
        throw new RequeteInvalideException("Aucun rôle APPRENANT, FORMATEUR ou ADMIN pour cet utilisateur");
    }
}
