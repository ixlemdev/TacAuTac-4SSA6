package tn.esprit.tacautac.profil.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.tacautac.profil.dto.NiveauEstimeEvent;
import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;
import tn.esprit.tacautac.profil.entity.Profil;
import tn.esprit.tacautac.profil.repository.ProfilRepository;
import tn.esprit.tacautac.profil.securite.UtilisateurCourantProvider;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfilServiceImplTest {

    @Mock ProfilRepository profilRepository;
    @Mock UtilisateurCourantProvider utilisateurs;
    @InjectMocks ProfilServiceImpl service;

    @Test
    void niveauMisAJourSiMemeLangue() {
        Profil p = Profil.builder().id("a1").langueCible(Langue.EN).niveauActuel(NiveauCecrl.B1).build();
        when(profilRepository.findById("a1")).thenReturn(Optional.of(p));

        service.mettreAJourNiveau(new NiveauEstimeEvent("a1", Langue.EN, NiveauCecrl.B1, NiveauCecrl.B2));

        assertThat(p.getNiveauActuel()).isEqualTo(NiveauCecrl.B2);
    }

    @Test
    void niveauIgnoreSiAutreLangue() {
        Profil p = Profil.builder().id("a1").langueCible(Langue.EN).niveauActuel(NiveauCecrl.B1).build();
        when(profilRepository.findById("a1")).thenReturn(Optional.of(p));

        service.mettreAJourNiveau(new NiveauEstimeEvent("a1", Langue.FR, NiveauCecrl.B1, NiveauCecrl.C1));

        assertThat(p.getNiveauActuel()).isEqualTo(NiveauCecrl.B1);
    }

    @Test
    void profilInconnuIgnore() {
        when(profilRepository.findById("x")).thenReturn(Optional.empty());
        service.mettreAJourNiveau(new NiveauEstimeEvent("x", Langue.EN, null, NiveauCecrl.B2));
    }
}
