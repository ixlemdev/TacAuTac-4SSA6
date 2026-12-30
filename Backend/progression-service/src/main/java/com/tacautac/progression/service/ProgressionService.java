package com.tacautac.progression.service;

import com.tacautac.progression.client.ProfilFeignClient;
import com.tacautac.progression.domain.entity.Alerte;
import com.tacautac.progression.domain.entity.HistoriqueScore;
import com.tacautac.progression.domain.entity.SuiviApprenant;
import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import com.tacautac.progression.domain.enums.TypeAlerte;
import com.tacautac.progression.dto.*;
import com.tacautac.progression.kafka.ProgressionKafkaProducer;
import com.tacautac.progression.repository.AlerteRepository;
import com.tacautac.progression.repository.HistoriqueScoreRepository;
import com.tacautac.progression.repository.SuiviApprenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProgressionService {

    /** Seuil US8 : baisse de score >= 15 points. */
    public static final double SEUIL_BAISSE_POINTS = 15.0;
    /** Seuil US8 : inactivité >= 14 jours. */
    public static final long SEUIL_INACTIVITE_JOURS = 14L;

    private final SuiviApprenantRepository suiviRepo;
    private final HistoriqueScoreRepository historiqueRepo;
    private final AlerteRepository alerteRepo;
    private final ProfilFeignClient profilClient;
    private final ProgressionKafkaProducer kafkaProducer;

    // ── Endpoints REST ────────────────────────────────────────────────────────

    /**
     * Récupère le suivi d'un apprenant (filtré par langue si précisée) avec
     * niveau estimé, écart avec la cible et moyennes par critère CECRL.
     */
    @Transactional(readOnly = true)
    public SuiviApprenantDTO getSuivi(String apprenantId, Langue langue) {
        SuiviApprenant suivi = (langue != null
                ? suiviRepo.findByApprenantIdAndLangue(apprenantId, langue)
                : suiviRepo.findFirstByApprenantIdOrderByDerniereActiviteDesc(apprenantId))
                .orElseThrow(() -> new EntityNotFoundException(
                        "Aucune activité trouvée pour apprenantId=" + apprenantId
                                + (langue != null ? " et langue=" + langue : "")));
        return toSuiviDTO(suivi);
    }

    /** Compatibilité sans filtre langue. */
    @Transactional(readOnly = true)
    public SuiviApprenantDTO getSuivi(String apprenantId) {
        return getSuivi(apprenantId, null);
    }

    /**
     * Contrat synchrone MS1 -> MS5 (Pièce 7) : retourne le niveau estimé pour (apprenantId, langue).
     * Lance EntityNotFoundException (404) si aucun niveau n'est encore connu.
     */
    @Transactional(readOnly = true)
    public NiveauProgressionResponse getNiveauPourLangue(String apprenantId, Langue langue) {
        SuiviApprenant suivi = suiviRepo.findByApprenantIdAndLangue(apprenantId, langue)
                .filter(s -> s.getNiveauEstime() != null)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Aucun niveau connu pour apprenantId=" + apprenantId + " et langue=" + langue));
        return NiveauProgressionResponse.builder()
                .apprenantId(suivi.getApprenantId())
                .langue(suivi.getLangue())
                .niveau(suivi.getNiveauEstime())
                .build();
    }

    /** Crée ou récupère le suivi d'un apprenant pour une langue. */
    @Transactional
    public SuiviApprenantDTO getSuiviOuCreer(String apprenantId, Langue langue, NiveauCecrl niveauCible) {
        Langue l = langue != null ? langue : Langue.FR;
        SuiviApprenant suivi = suiviRepo.findByApprenantIdAndLangue(apprenantId, l)
                .orElseGet(() -> suiviRepo.save(
                        SuiviApprenant.builder()
                                .apprenantId(apprenantId)
                                .langue(l)
                                .niveauCible(niveauCible != null ? niveauCible : NiveauCecrl.B2)
                                .build()));
        return toSuiviDTO(suivi);
    }

    /**
     * Retourne l'historique des scores (du plus récent au plus ancien),
     * filtrable par période (du, au) et par critère.
     */
    @Transactional(readOnly = true)
    public List<HistoriqueScoreDTO> getHistorique(
            String apprenantId, String critere, LocalDate du, LocalDate au) {
        if (suiviRepo.findFirstByApprenantIdOrderByDerniereActiviteDesc(apprenantId).isEmpty()) {
            throw new EntityNotFoundException(
                    "Aucune activité trouvée pour apprenantId=" + apprenantId);
        }

        List<HistoriqueScore> scores;
        if (du != null || au != null) {
            LocalDateTime debut = du != null ? du.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0);
            LocalDateTime fin = au != null ? au.atTime(LocalTime.MAX) : LocalDateTime.now().plusYears(100);
            scores = historiqueRepo.findBySuivi_ApprenantIdAndDateBetweenOrderByDateDesc(
                    apprenantId, debut, fin);
        } else {
            scores = historiqueRepo.findBySuivi_ApprenantIdOrderByDateDesc(apprenantId);
        }

        return scores.stream()
                .map(this::toHistoriqueDTO)
                .map(dto -> garderCritere(dto, critere))
                .collect(Collectors.toList());
    }

    /** Avec un critère, seuls ce critère et le score global restent dans la réponse. */
    private HistoriqueScoreDTO garderCritere(HistoriqueScoreDTO dto, String critere) {
        if (critere == null || critere.isBlank()) {
            return dto;
        }
        String c = critere.toLowerCase(Locale.ROOT);
        if (!List.of("prononciation", "fluidite", "intonation", "lexique", "grammaire", "coherence").contains(c)) {
            throw new IllegalArgumentException("Critère inconnu : " + critere);
        }
        if (!c.equals("prononciation")) dto.setScorePrononciation(null);
        if (!c.equals("fluidite")) dto.setScoreFluidite(null);
        if (!c.equals("intonation")) dto.setScoreIntonation(null);
        if (!c.equals("lexique")) dto.setScoreLexique(null);
        if (!c.equals("grammaire")) dto.setScoreGrammaire(null);
        if (!c.equals("coherence")) dto.setScoreCoherence(null);
        return dto;
    }

    /** Compatibilité sans bornes de dates. */
    @Transactional(readOnly = true)
    public List<HistoriqueScoreDTO> getHistorique(String apprenantId, String critere) {
        return getHistorique(apprenantId, critere, null, null);
    }

    /** Synthèse d'un groupe pour le formateur (niveau + tendance, repli partiel si MS1 indisponible). */
    @Transactional(readOnly = true)
    public GroupeSyntheseDTO getSyntheseGroupe(Long groupeId) {
        List<ProfilDTO> membres = profilClient.getGroupeMembres(groupeId);
        boolean disponible = membres != null;

        if (!disponible) {
            return GroupeSyntheseDTO.builder()
                    .groupeId(groupeId)
                    .membres(Collections.emptyList())
                    .profilServiceDisponible(false)
                    .message("groupe indisponible")
                    .build();
        }

        List<GroupeSyntheseDTO.MembreSyntheseDTO> syntheses = membres.stream()
                .map(profil -> {
                    Optional<SuiviApprenant> opt = suiviRepo.findFirstByApprenantIdOrderByDerniereActiviteDesc(profil.getId());
                    Double moyenne = opt.map(this::calculerMoyenneGlobale).orElse(null);
                    String tendance = opt.map(this::calculerTendance).orElse("INCONNU");
                    return GroupeSyntheseDTO.MembreSyntheseDTO.builder()
                            .apprenantId(profil.getId())
                            .nom(profil.getNom())
                            .prenom(profil.getPrenom())
                            .niveauEstime(opt.map(s -> s.getNiveauEstime() != null
                                    ? s.getNiveauEstime().name() : null).orElse(null))
                            .scoreMoyenGlobal(moyenne)
                            .tendance(tendance)
                            .nbSeances(opt.map(SuiviApprenant::getNbSeances).orElse(0))
                            .build();
                })
                .collect(Collectors.toList());

        return GroupeSyntheseDTO.builder()
                .groupeId(groupeId)
                .membres(syntheses)
                .profilServiceDisponible(true)
                .message(null)
                .build();
    }

    /** Retourne les alertes d'un apprenant. */
    @Transactional(readOnly = true)
    public List<AlerteDTO> getAlertesApprenant(String apprenantId, boolean traitee) {
        return alerteRepo.findBySuivi_ApprenantIdAndTraitee(apprenantId, traitee)
                .stream().map(this::toAlerteDTO).collect(Collectors.toList());
    }

    /** Retourne les alertes d'un groupe via les membres retournés par MS1. */
    @Transactional(readOnly = true)
    public List<AlerteDTO> getAlertesGroupe(Long groupeId, boolean traitee) {
        List<ProfilDTO> membres = profilClient.getGroupeMembres(groupeId);
        if (membres == null || membres.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> ids = membres.stream().map(ProfilDTO::getId).collect(Collectors.toList());
        return alerteRepo.findBySuivi_ApprenantIdInAndTraitee(ids, traitee)
                .stream().map(this::toAlerteDTO).collect(Collectors.toList());
    }

    /** Marque une alerte comme traitée (ou selon le champ traitee fourni) et retourne HTTP 200. */
    @Transactional
    public AlerteDTO traiterAlerte(Long alerteId, Boolean traitee) {
        Alerte alerte = alerteRepo.findById(alerteId)
                .orElseThrow(() -> new EntityNotFoundException("Alerte non trouvée id=" + alerteId));
        alerte.setTraitee(traitee == null || traitee);
        return toAlerteDTO(alerteRepo.save(alerte));
    }

    /** Compatibilité sans argument traitee (marque traitée = true). */
    @Transactional
    public AlerteDTO traiterAlerte(Long alerteId) {
        return traiterAlerte(alerteId, Boolean.TRUE);
    }

    /**
     * Détecte les apprenants inactifs depuis 14 jours ou plus (US8)
     * et crée une alerte INACTIVITE sans doublon non traité.
     */
    @Transactional
    public int detecterAlertesInactivite() {
        LocalDateTime limite = LocalDateTime.now().minusDays(SEUIL_INACTIVITE_JOURS);
        int creees = 0;
        for (SuiviApprenant suivi : suiviRepo.findAll()) {
            if (suivi.getDerniereActivite() != null
                    && suivi.getDerniereActivite().isBefore(limite)
                    && !alerteRepo.existsBySuivi_IdAndTypeAndTraitee(
                            suivi.getId(), TypeAlerte.INACTIVITE, false)) {
                creerAlerte(suivi, TypeAlerte.INACTIVITE,
                        "Aucune activité orale depuis plus de " + SEUIL_INACTIVITE_JOURS + " jours.");
                creees++;
            }
        }
        return creees;
    }

    // ── Gestionnaires d'événements Kafka ──────────────────────────────────────

    /**
     * Enregistre un résultat d'analyse reçu via Kafka (analyse.terminee).
     * Idempotent : ignoré si analyseId déjà présent.
     */
    @Transactional
    public void enregistrerAnalyse(AnalyseResultatEvent event) {
        if (historiqueRepo.findByAnalyseId(event.getAnalyseId()).isPresent()) {
            log.info("[Idempotence] analyseId={} déjà enregistré, ignoré.", event.getAnalyseId());
            return;
        }

        Langue langueEvent = event.getLangue() != null ? event.getLangue() : Langue.FR;
        SuiviApprenant suivi = suiviRepo.findByApprenantIdAndLangue(event.getApprenantId(), langueEvent)
                .orElseGet(() -> suiviRepo.save(
                        SuiviApprenant.builder()
                                .apprenantId(event.getApprenantId())
                                .langue(langueEvent)
                                .niveauCible(event.getNiveau() != null ? event.getNiveau() : NiveauCecrl.B2)
                                .build()));

        HistoriqueScore hs = HistoriqueScore.builder()
                .suivi(suivi)
                .analyseId(event.getAnalyseId())
                .enregistrementId(event.getEnregistrementId())
                .source(event.getContexte())
                .niveauSujet(event.getNiveau())
                .date(event.getDate() != null ? event.getDate() : LocalDateTime.now())
                .scorePrononciation(event.getPrononciation())
                .scoreFluidite(event.getFluidite())
                .scoreIntonation(event.getIntonation())
                .scoreLexique(event.getLexique())
                .scoreGrammaire(event.getGrammaire())
                .scoreCoherence(event.getCoherence())
                .scoreGlobal(event.getScoreGlobal())
                .build();
        historiqueRepo.save(hs);

        suivi.setNbSeances(suivi.getNbSeances() + 1);
        suivi.setDerniereActivite(LocalDateTime.now());
        mettreAJourNiveauEstimeEtPublier(suivi);
        detecterAlertes(suivi);
        suiviRepo.save(suivi);

        log.info("Analyse {} enregistrée pour apprenant {} ({}).",
                event.getAnalyseId(), event.getApprenantId(), langueEvent);
    }

    /** Met à jour les scores validés/ajustés par un formateur (analyse.validee). */
    @Transactional
    public void validerAnalyse(AnalyseValideeEvent event) {
        historiqueRepo.findByAnalyseId(event.getAnalyseId()).ifPresent(hs -> {
            hs.setScorePrononciation(event.getPrononciation());
            hs.setScoreFluidite(event.getFluidite());
            hs.setScoreIntonation(event.getIntonation());
            hs.setScoreLexique(event.getLexique());
            hs.setScoreGrammaire(event.getGrammaire());
            hs.setScoreCoherence(event.getCoherence());
            hs.setScoreGlobal(event.getScoreGlobal());
            hs.setValideParFormateur(true);
            historiqueRepo.save(hs);

            SuiviApprenant suivi = hs.getSuivi();
            mettreAJourNiveauEstimeEtPublier(suivi);
            suiviRepo.save(suivi);
            log.info("Analyse {} validée par formateur {}.", event.getAnalyseId(), event.getFormateurId());
        });
    }

    /** Traite la fin d'une épreuve blanche (examen.termine). */
    @Transactional
    public void traiterExamenTermine(ExamenTermineEvent event) {
        Langue langueEvent = event.getLangue() != null ? event.getLangue() : Langue.FR;
        SuiviApprenant suivi = suiviRepo.findByApprenantIdAndLangue(event.getApprenantId(), langueEvent)
                .orElseGet(() -> suiviRepo.save(
                        SuiviApprenant.builder()
                                .apprenantId(event.getApprenantId())
                                .langue(langueEvent)
                                .niveauCible(NiveauCecrl.B2)
                                .build()));

        if (event.getNiveauAtteint() != null
                && !event.getNiveauAtteint().equals(suivi.getNiveauEstime())) {
            NiveauCecrl ancien = suivi.getNiveauEstime();
            suivi.setNiveauEstime(event.getNiveauAtteint());
            suivi.setDerniereActivite(LocalDateTime.now());
            suiviRepo.save(suivi);

            publierNiveauSiChanged(suivi, ancien, event.getNiveauAtteint());
            creerAlerte(suivi, TypeAlerte.NIVEAU_ATTEINT,
                    "Niveau " + event.getNiveauAtteint() + " atteint lors de l'examen "
                            + event.getCertification() + ".");
        }
    }

    /** Purge l'historique correspondant lors de la suppression d'un audio (RGPD). */
    @Transactional
    public void supprimerAnalyse(EnregistrementSupprimeEvent event) {
        // l'analyseId peut manquer si l'audio a été supprimé avant la fin de l'analyse
        List<HistoriqueScore> scores = event.getAnalyseId() != null
                ? historiqueRepo.findByAnalyseId(event.getAnalyseId()).stream().toList()
                : historiqueRepo.findByEnregistrementId(event.getEnregistrementId());
        for (HistoriqueScore hs : scores) {
            SuiviApprenant suivi = hs.getSuivi();
            historiqueRepo.delete(hs);
            historiqueRepo.flush();
            suivi.setNbSeances(Math.max(0, suivi.getNbSeances() - 1));
            mettreAJourNiveauEstimeEtPublier(suivi);
            log.info("[RGPD] HistoriqueScore supprimé pour analyseId={}", hs.getAnalyseId());
        }
    }

    // ── Logique métier privée ─────────────────────────────────────────────────

    private void mettreAJourNiveauEstimeEtPublier(SuiviApprenant suivi) {
        List<HistoriqueScore> recent = historiqueRepo
                .findBySuivi_IdOrderByDateDesc(suivi.getId())
                .stream().limit(5).collect(Collectors.toList());
        if (recent.isEmpty()) return;

        double moy = recent.stream()
                .mapToDouble(h -> h.getScoreGlobal() != null ? h.getScoreGlobal() : 0.0)
                .average().orElse(0.0);

        NiveauCecrl nouveauNiveau;
        if      (moy >= 85) nouveauNiveau = NiveauCecrl.C2;
        else if (moy >= 70) nouveauNiveau = NiveauCecrl.C1;
        else if (moy >= 55) nouveauNiveau = NiveauCecrl.B2;
        else                nouveauNiveau = NiveauCecrl.B1;

        // 92 sur un sujet B2 ne prouve pas un niveau C2 : au plus un niveau au-dessus du sujet le plus difficile
        int plafond = recent.stream()
                .filter(h -> h.getNiveauSujet() != null)
                .mapToInt(h -> h.getNiveauSujet().ordinal() + 1)
                .max().orElse(NiveauCecrl.C2.ordinal());
        if (nouveauNiveau.ordinal() > plafond) nouveauNiveau = NiveauCecrl.values()[plafond];

        NiveauCecrl ancien = suivi.getNiveauEstime();
        if (!nouveauNiveau.equals(ancien)) {
            suivi.setNiveauEstime(nouveauNiveau);
            publierNiveauSiChanged(suivi, ancien, nouveauNiveau);
        }
    }

    private void publierNiveauSiChanged(SuiviApprenant suivi, NiveauCecrl ancien, NiveauCecrl nouveau) {
        kafkaProducer.publierNiveauEstimeMaj(NiveauEstimeMajEvent.builder()
                .apprenantId(suivi.getApprenantId())
                .langue(suivi.getLangue())
                .ancienNiveau(ancien)
                .nouveauNiveau(nouveau)
                .build());
    }

    private void detecterAlertes(SuiviApprenant suivi) {
        List<HistoriqueScore> recent = historiqueRepo
                .findBySuivi_IdOrderByDateDesc(suivi.getId())
                .stream().limit(5).collect(Collectors.toList());

        // Alerte US8 : baisse >= 15 points par rapport à la moyenne précédente
        if (recent.size() >= 2 && recent.get(0).getScoreGlobal() != null) {
            double dernier = recent.get(0).getScoreGlobal();
            double moyPrecedente = recent.stream()
                    .skip(1)
                    .filter(h -> h.getScoreGlobal() != null)
                    .mapToDouble(HistoriqueScore::getScoreGlobal)
                    .average()
                    .orElse(Double.NaN);

            if (!Double.isNaN(moyPrecedente) && (moyPrecedente - dernier) >= SEUIL_BAISSE_POINTS) {
                creerAlerte(suivi, TypeAlerte.BAISSE_SCORE,
                        String.format(Locale.ROOT,
                                "Baisse de score de %.1f points (dernier : %.1f, moyenne précédente : %.1f).",
                                (moyPrecedente - dernier), dernier, moyPrecedente));
            }
        }

        // Alerte niveau atteint
        if (suivi.getNiveauEstime() != null
                && suivi.getNiveauEstime().ordinal() >= suivi.getNiveauCible().ordinal()
                && !alerteRepo.existsBySuivi_IdAndTypeAndTraitee(
                        suivi.getId(), TypeAlerte.NIVEAU_ATTEINT, false)) {
            creerAlerte(suivi, TypeAlerte.NIVEAU_ATTEINT,
                    "L'apprenant a atteint son niveau cible " + suivi.getNiveauCible() + ".");
        }
    }

    private void creerAlerte(SuiviApprenant suivi, TypeAlerte type, String message) {
        Alerte saved = alerteRepo.save(Alerte.builder()
                .suivi(suivi)
                .type(type)
                .message(message)
                .date(LocalDateTime.now())
                .build());

        kafkaProducer.publierAlerteCreee(AlerteCreeeEvent.builder()
                .alerteId(saved.getId())
                .apprenantId(suivi.getApprenantId())
                .type(saved.getType())
                .message(saved.getMessage())
                .date(saved.getDate())
                .build());

        log.info("Alerte {} créée pour apprenant {}.", type, suivi.getApprenantId());
    }

    private double calculerMoyenneGlobale(SuiviApprenant suivi) {
        return historiqueRepo.findBySuivi_IdOrderByDateDesc(suivi.getId())
                .stream()
                .limit(5)
                .mapToDouble(h -> h.getScoreGlobal() != null ? h.getScoreGlobal() : 0.0)
                .average().orElse(0.0);
    }

    private String calculerTendance(SuiviApprenant suivi) {
        List<HistoriqueScore> recent = historiqueRepo.findBySuivi_IdOrderByDateDesc(suivi.getId())
                .stream()
                .filter(h -> h.getScoreGlobal() != null)
                .limit(5)
                .collect(Collectors.toList());
        if (recent.size() < 2) {
            return "INCONNU";
        }
        double dernier = recent.get(0).getScoreGlobal();
        double moyPrecedente = recent.stream().skip(1)
                .mapToDouble(HistoriqueScore::getScoreGlobal)
                .average().orElse(dernier);
        double diff = dernier - moyPrecedente;
        if (diff >= 5.0) return "HAUSSE";
        if (diff <= -5.0) return "BAISSE";
        return "STABLE";
    }

    private Map<String, Double> calculerMoyennesParCritere(SuiviApprenant suivi) {
        List<HistoriqueScore> scores = historiqueRepo.findBySuivi_IdOrderByDateDesc(suivi.getId());
        Map<String, Double> moyennes = new LinkedHashMap<>();
        moyennes.put("prononciation", moyenneCritere(scores, HistoriqueScore::getScorePrononciation));
        moyennes.put("fluidite", moyenneCritere(scores, HistoriqueScore::getScoreFluidite));
        moyennes.put("intonation", moyenneCritere(scores, HistoriqueScore::getScoreIntonation));
        moyennes.put("lexique", moyenneCritere(scores, HistoriqueScore::getScoreLexique));
        moyennes.put("grammaire", moyenneCritere(scores, HistoriqueScore::getScoreGrammaire));
        moyennes.put("coherence", moyenneCritere(scores, HistoriqueScore::getScoreCoherence));
        return moyennes;
    }

    private Double moyenneCritere(List<HistoriqueScore> scores, Function<HistoriqueScore, Double> getter) {
        OptionalDouble avg = scores.stream()
                .map(getter)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average();
        return avg.isPresent() ? Math.round(avg.getAsDouble() * 100.0) / 100.0 : null;
    }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private SuiviApprenantDTO toSuiviDTO(SuiviApprenant s) {
        Integer ecart = (s.getNiveauEstime() != null && s.getNiveauCible() != null)
                ? s.getNiveauEstime().ordinal() - s.getNiveauCible().ordinal()
                : null;
        return SuiviApprenantDTO.builder()
                .id(s.getId())
                .apprenantId(s.getApprenantId())
                .langue(s.getLangue())
                .niveauCible(s.getNiveauCible())
                .niveauEstime(s.getNiveauEstime())
                .ecartCible(ecart)
                .moyennesParCritere(calculerMoyennesParCritere(s))
                .nbSeances(s.getNbSeances())
                .derniereActivite(s.getDerniereActivite())
                .build();
    }

    private HistoriqueScoreDTO toHistoriqueDTO(HistoriqueScore h) {
        return HistoriqueScoreDTO.builder()
                .id(h.getId())
                .apprenantId(h.getSuivi().getApprenantId())
                .analyseId(h.getAnalyseId())
                .enregistrementId(h.getEnregistrementId())
                .source(h.getSource())
                .niveauSujet(h.getNiveauSujet())
                .date(h.getDate())
                .scorePrononciation(h.getScorePrononciation())
                .scoreFluidite(h.getScoreFluidite())
                .scoreIntonation(h.getScoreIntonation())
                .scoreLexique(h.getScoreLexique())
                .scoreGrammaire(h.getScoreGrammaire())
                .scoreCoherence(h.getScoreCoherence())
                .scoreGlobal(h.getScoreGlobal())
                .valideParFormateur(h.isValideParFormateur())
                .build();
    }

    private AlerteDTO toAlerteDTO(Alerte a) {
        return AlerteDTO.builder()
                .id(a.getId())
                .apprenantId(a.getSuivi().getApprenantId())
                .type(a.getType())
                .message(a.getMessage())
                .date(a.getDate())
                .traitee(a.isTraitee())
                .build();
    }
}
