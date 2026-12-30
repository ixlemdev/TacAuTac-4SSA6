package com.tacautac.progression;

import com.tacautac.progression.client.ProfilFeignClient;
import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import com.tacautac.progression.domain.enums.SourceScore;
import com.tacautac.progression.domain.enums.TypeAlerte;
import com.tacautac.progression.dto.*;
import com.tacautac.progression.kafka.ProgressionKafkaProducer;
import com.tacautac.progression.repository.AlerteRepository;
import com.tacautac.progression.repository.HistoriqueScoreRepository;
import com.tacautac.progression.repository.SuiviApprenantRepository;
import com.tacautac.progression.service.ProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class ProgressionServiceH2Test {

    @Autowired
    private ProgressionService progressionService;

    @Autowired
    private SuiviApprenantRepository suiviRepo;

    @Autowired
    private HistoriqueScoreRepository historiqueRepo;

    @Autowired
    private AlerteRepository alerteRepo;

    @MockBean
    private ProfilFeignClient profilFeignClient;

    @MockBean
    private ProgressionKafkaProducer kafkaProducer;

    @BeforeEach
    void cleanDb() {
        alerteRepo.deleteAll();
        historiqueRepo.deleteAll();
        suiviRepo.deleteAll();
    }

    @Test
    void enregistrerAnalyse_estIdempotentEtPublieEvenements() {
        AnalyseResultatEvent event = AnalyseResultatEvent.builder()
                .analyseId("an-001")
                .enregistrementId(101L)
                .apprenantId("user-uuid-1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .niveauSujet(NiveauCecrl.B2)
                .date(LocalDateTime.now())
                .scorePrononciation(75.0)
                .scoreFluidite(72.0)
                .scoreIntonation(70.0)
                .scoreLexique(74.0)
                .scoreGrammaire(71.0)
                .scoreCoherence(73.0)
                .scoreGlobal(72.5)
                .build();

        progressionService.enregistrerAnalyse(event);
        progressionService.enregistrerAnalyse(event); // doublon Kafka

        List<HistoriqueScoreDTO> historique = progressionService.getHistorique("user-uuid-1", null);
        assertThat(historique).hasSize(1);
        assertThat(historique.get(0).getEnregistrementId()).isEqualTo(101L);
        assertThat(historique.get(0).getNiveauSujet()).isEqualTo(NiveauCecrl.B2);

        SuiviApprenantDTO suivi = progressionService.getSuivi("user-uuid-1");
        assertThat(suivi.getNiveauEstime()).isEqualTo(NiveauCecrl.C1);
        assertThat(suivi.getNbSeances()).isEqualTo(1);

        verify(kafkaProducer, times(1)).publierNiveauEstimeMaj(any(NiveauEstimeMajEvent.class));
        verify(kafkaProducer, times(1)).publierAlerteCreee(any(AlerteCreeeEvent.class));
    }

    @Test
    void validerAnalyse_metAJourScoresEtFlagFormateur() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-002")
                .enregistrementId(102L)
                .apprenantId("user-uuid-2")
                .langue(Langue.EN)
                .source(SourceScore.EXAMEN)
                .niveauSujet(NiveauCecrl.B2)
                .scoreGlobal(60.0)
                .build());

        progressionService.validerAnalyse(AnalyseValideeEvent.builder()
                .analyseId("an-002")
                .enregistrementId(102L)
                .apprenantId("user-uuid-2")
                .scoreGlobal(88.0)
                .formateurId("formateur-1")
                .build());

        List<HistoriqueScoreDTO> hist = progressionService.getHistorique("user-uuid-2", null);
        assertThat(hist).hasSize(1);
        assertThat(hist.get(0).isValideParFormateur()).isTrue();
        assertThat(hist.get(0).getScoreGlobal()).isEqualTo(88.0);
        assertThat(progressionService.getSuivi("user-uuid-2").getNiveauEstime())
                .isEqualTo(NiveauCecrl.C2);
    }

    @Test
    void supprimerAnalyse_effaceEntreeHistorique() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-003")
                .enregistrementId(103L)
                .apprenantId("user-uuid-3")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .scoreGlobal(50.0)
                .build());

        progressionService.supprimerAnalyse(EnregistrementSupprimeEvent.builder()
                .enregistrementId(103L)
                .analyseId("an-003")
                .apprenantId("user-uuid-3")
                .build());

        assertThat(progressionService.getHistorique("user-uuid-3", null)).isEmpty();
    }

    @Test
    void syntheseGroupe_quandMS1Indisponible_retourneRepliPartiel() {
        when(profilFeignClient.getGroupeMembres(10L)).thenReturn(Collections.emptyList());

        GroupeSyntheseDTO synthese = progressionService.getSyntheseGroupe(10L);
        assertThat(synthese.isProfilServiceDisponible()).isFalse();
        assertThat(synthese.getMessage()).isEqualTo("groupe indisponible");
        assertThat(synthese.getMembres()).isEmpty();
    }

    @Test
    void traiterAlerte_marqueTraiteeEtRetourneDTO() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-004")
                .apprenantId("user-uuid-4")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .scoreGlobal(80.0)
                .build());

        List<AlerteDTO> alertes = progressionService.getAlertesApprenant("user-uuid-4", false);
        assertThat(alertes).isNotEmpty();
        assertThat(alertes.get(0).getType()).isEqualTo(TypeAlerte.NIVEAU_ATTEINT);

        AlerteDTO traitee = progressionService.traiterAlerte(alertes.get(0).getId());
        assertThat(traitee.isTraitee()).isTrue();
    }

    @Test
    void getNiveauPourLangue_respecteContratMS1EtSepareFRetEN() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-fr-1")
                .apprenantId("a1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .scoreGlobal(75.0) // C1
                .build());

        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-en-1")
                .apprenantId("a1")
                .langue(Langue.EN)
                .source(SourceScore.ENTRAINEMENT)
                .scoreGlobal(45.0) // B1
                .build());

        NiveauProgressionResponse respFr = progressionService.getNiveauPourLangue("a1", Langue.FR);
        assertThat(respFr.getApprenantId()).isEqualTo("a1");
        assertThat(respFr.getLangue()).isEqualTo(Langue.FR);
        assertThat(respFr.getNiveau()).isEqualTo(NiveauCecrl.C1);

        NiveauProgressionResponse respEn = progressionService.getNiveauPourLangue("a1", Langue.EN);
        assertThat(respEn.getApprenantId()).isEqualTo("a1");
        assertThat(respEn.getLangue()).isEqualTo(Langue.EN);
        assertThat(respEn.getNiveau()).isEqualTo(NiveauCecrl.B1);

        assertThatThrownBy(() -> progressionService.getNiveauPourLangue("inconnu", Langue.EN))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class);
    }

    @Test
    void getSuivi_calculeEcartCibleEtMoyennesParCritere() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-m-1")
                .apprenantId("m1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .scorePrononciation(60.0)
                .scoreFluidite(70.0)
                .scoreIntonation(80.0)
                .scoreLexique(65.0)
                .scoreGrammaire(75.0)
                .scoreCoherence(85.0)
                .scoreGlobal(72.5) // C1 vs cible B2 => ecart = +1
                .build());

        SuiviApprenantDTO dto = progressionService.getSuivi("m1", Langue.FR);
        assertThat(dto.getNiveauEstime()).isEqualTo(NiveauCecrl.C1);
        assertThat(dto.getEcartCible()).isEqualTo(1);
        assertThat(dto.getMoyennesParCritere())
                .containsEntry("prononciation", 60.0)
                .containsEntry("coherence", 85.0);
    }

    @Test
    void detecterAlertes_baisse15PointsEtInactivite14Jours() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-b-1")
                .apprenantId("b1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .date(LocalDateTime.now().minusDays(2))
                .scoreGlobal(80.0)
                .build());

        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-b-2")
                .apprenantId("b1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .date(LocalDateTime.now().minusDays(1))
                .scoreGlobal(60.0) // baisse de 20 pts (>= 15)
                .build());

        List<AlerteDTO> alertesBaisse = progressionService.getAlertesApprenant("b1", false);
        assertThat(alertesBaisse).anyMatch(a -> a.getType() == TypeAlerte.BAISSE_SCORE);

        // Filtrage période du/au
        List<HistoriqueScoreDTO> filtre = progressionService.getHistorique(
                "b1", null, LocalDate.now().minusDays(1), LocalDate.now());
        assertThat(filtre).hasSize(1);
        assertThat(filtre.get(0).getAnalyseId()).isEqualTo("an-b-2");

        // Simule 15 jours d'inactivité
        var suivi = suiviRepo.findByApprenantIdAndLangue("b1", Langue.FR).orElseThrow();
        suivi.setDerniereActivite(LocalDateTime.now().minusDays(15));
        suiviRepo.save(suivi);

        int creees = progressionService.detecterAlertesInactivite();
        assertThat(creees).isEqualTo(1);
        assertThat(progressionService.getAlertesApprenant("b1", false))
                .anyMatch(a -> a.getType() == TypeAlerte.INACTIVITE);
    }

    @Test
    void syntheseGroupe_retourneTendanceQuandMS1Disponible() {
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-t-1")
                .apprenantId("t1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .date(LocalDateTime.now().minusDays(2))
                .scoreGlobal(50.0)
                .build());
        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("an-t-2")
                .apprenantId("t1")
                .langue(Langue.FR)
                .source(SourceScore.ENTRAINEMENT)
                .date(LocalDateTime.now().minusDays(1))
                .scoreGlobal(70.0) // +20 => HAUSSE
                .build());

        when(profilFeignClient.getGroupeMembres(1L)).thenReturn(List.of(
                ProfilDTO.builder().id("t1").nom("Hafsi").prenom("Ramez").build()));

        GroupeSyntheseDTO synthese = progressionService.getSyntheseGroupe(1L);
        assertThat(synthese.isProfilServiceDisponible()).isTrue();
        assertThat(synthese.getMembres()).hasSize(1);
        assertThat(synthese.getMembres().get(0).getTendance()).isEqualTo("HAUSSE");
    }
}
