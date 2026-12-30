package com.tacautac.progression.domain.entity;

import com.tacautac.progression.domain.enums.NiveauCecrl;
import com.tacautac.progression.domain.enums.SourceScore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entité HistoriqueScore : stocke chaque analyse reçue (entraînement ou examen).
 * Contrainte UNIQUE sur analyseId pour l'idempotence Kafka.
 */
@Entity
@Table(name = "historique_score",
       uniqueConstraints = @UniqueConstraint(columnNames = "analyse_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistoriqueScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "suivi_id", nullable = false)
    private SuiviApprenant suivi;

    @Column(name = "analyse_id", nullable = false, unique = true)
    private String analyseId;

    @Column(name = "enregistrement_id")
    private Long enregistrementId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SourceScore source;

    @Enumerated(EnumType.STRING)
    @Column(name = "niveau_sujet", length = 2)
    private NiveauCecrl niveauSujet;

    @Column(nullable = false)
    private LocalDateTime date;

    @Column(name = "score_prononciation")
    private Double scorePrononciation;

    @Column(name = "score_fluidite")
    private Double scoreFluidite;

    @Column(name = "score_intonation")
    private Double scoreIntonation;

    @Column(name = "score_lexique")
    private Double scoreLexique;

    @Column(name = "score_grammaire")
    private Double scoreGrammaire;

    @Column(name = "score_coherence")
    private Double scoreCoherence;

    @Column(name = "score_global")
    private Double scoreGlobal;

    @Column(name = "valide_par_formateur", nullable = false)
    @Builder.Default
    private boolean valideParFormateur = false;
}
