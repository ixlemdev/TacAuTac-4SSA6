package com.tacautac.contenu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.tacautac.contenu.dto.RelanceDto;
import com.tacautac.contenu.dto.RelanceRequest;
import com.tacautac.contenu.dto.SujetDto;
import com.tacautac.contenu.dto.SujetRequest;
import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;
import com.tacautac.contenu.exception.AccesRefuseException;
import com.tacautac.contenu.exception.RessourceIntrouvableException;
import com.tacautac.contenu.repository.SujetRepository;
import com.tacautac.contenu.securite.Utilisateur;
import com.tacautac.contenu.service.SujetService;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

/** Règles métier des sujets, sans Spring ni base. */
@ExtendWith(MockitoExtension.class)
class SujetServiceTests {

    private static final Utilisateur AUTEUR = new Utilisateur("formateur-1", false);

    @Mock
    private SujetRepository sujets;
    @Mock
    private ApplicationEventPublisher evenements;
    @InjectMocks
    private SujetService service;

    private static SujetRequest demande(String certification, List<RelanceRequest> relances) {
        return new SujetRequest(" Titre ", Langue.FR, NiveauCecrl.B2, TypeTache.DEBAT, certification, "Consigne",
                null, 600, 60, relances);
    }

    @Test
    void creerPrendLAuteurDuJetonEtNettoieLesTextes() {
        when(sujets.save(any())).thenAnswer(appel -> appel.getArgument(0));

        SujetDto sujet = service.creer(demande("  ", null), AUTEUR);

        assertThat(sujet.formateurId()).isEqualTo("formateur-1");
        assertThat(sujet.titre()).isEqualTo("Titre");
        assertThat(sujet.certification()).isNull();
        assertThat(sujet.actif()).isTrue();
        assertThat(sujet.relances()).isEmpty();
    }

    @Test
    void lesRelancesSontTrieesEtNumeroteesParDefaut() {
        when(sujets.save(any())).thenAnswer(appel -> appel.getArgument(0));

        List<RelanceRequest> sansOrdre = List.of(new RelanceRequest("a", null), new RelanceRequest("b", null));
        assertThat(service.creer(demande("DELF", sansOrdre), AUTEUR).relances())
                .extracting(RelanceDto::ordre).containsExactly(1, 2);

        List<RelanceRequest> avecOrdre = List.of(new RelanceRequest("a", 2), new RelanceRequest("b", 1));
        assertThat(service.creer(demande("DELF", avecOrdre), AUTEUR).relances())
                .extracting(RelanceDto::texte).containsExactly("b", "a");
    }

    @Test
    void seulLAuteurOuUnAdminArchive() {
        Sujet sujet = new Sujet("formateur-1");
        when(sujets.findById(1L)).thenReturn(Optional.of(sujet));

        assertThatThrownBy(() -> service.archiver(1L, new Utilisateur("formateur-2", false)))
                .isInstanceOf(AccesRefuseException.class);
        assertThat(sujet.isActif()).isTrue();

        service.archiver(1L, new Utilisateur("admin-1", true));
        assertThat(sujet.isActif()).isFalse();
    }

    @Test
    void leTirageAtteintTousLesSujetsPossibles() {
        when(sujets.idsPourTirage(Langue.FR, NiveauCecrl.B2, "DELF")).thenReturn(List.of(1L, 2L));
        when(sujets.findById(any())).thenAnswer(appel -> {
            Sujet sujet = new Sujet("formateur-1");
            sujet.modifier("sujet " + appel.getArgument(0), Langue.FR, NiveauCecrl.B2, TypeTache.DEBAT, "DELF",
                    "Consigne", null, null, 60);
            return Optional.of(sujet);
        });

        Set<String> tires = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            tires.add(service.tirer(Langue.FR, NiveauCecrl.B2, " DELF ").titre());
        }
        assertThat(tires).containsExactlyInAnyOrder("sujet 1", "sujet 2");
    }

    @Test
    void leTirageSansSujetEchoue() {
        when(sujets.idsPourTirage(Langue.EN, NiveauCecrl.C2, null)).thenReturn(List.of());
        assertThatThrownBy(() -> service.tirer(Langue.EN, NiveauCecrl.C2, null))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
