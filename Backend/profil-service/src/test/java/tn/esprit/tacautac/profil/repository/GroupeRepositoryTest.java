package tn.esprit.tacautac.profil.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import tn.esprit.tacautac.profil.entity.*;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class GroupeRepositoryTest {

    @Autowired ProfilRepository profilRepository;
    @Autowired EtablissementRepository etablissementRepository;
    @Autowired GroupeRepository groupeRepository;

    @Test
    void rechercheParFormateurEtParMembre() {
        Profil formateur = profilRepository.save(Profil.builder().id("f1").nom("Ben Ali").prenom("Sami")
                .role(RoleMetier.FORMATEUR).build());
        Profil apprenant = profilRepository.save(Profil.builder().id("a1").nom("Trabelsi").prenom("Lina")
                .role(RoleMetier.APPRENANT).langueCible(Langue.EN).niveauCible(NiveauCecrl.B2).build());
        Etablissement esprit = etablissementRepository.save(Etablissement.builder().nom("ESPRIT").ville("Tunis").build());

        Groupe groupe = Groupe.builder().nom("Anglais B2").langue(Langue.EN).niveau(NiveauCecrl.B2)
                .formateurId(formateur.getId()).etablissement(esprit).build();
        groupe.ajouterMembre(apprenant);
        groupeRepository.save(groupe);

        assertThat(groupeRepository.findByEtablissementId(esprit.getId())).hasSize(1);
        assertThat(groupeRepository.findByFormateurId("f1")).hasSize(1);
        assertThat(groupeRepository.findByMembres_Id("a1")).hasSize(1);
        assertThat(groupeRepository.findByFormateurIdAndMembres_Id("f1", "a1")).hasSize(1);
        assertThat(groupeRepository.findByFormateurIdAndMembres_Id("f1", "inconnu")).isEmpty();
    }
}
