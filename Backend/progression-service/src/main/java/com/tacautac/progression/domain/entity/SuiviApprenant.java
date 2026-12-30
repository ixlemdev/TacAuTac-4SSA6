package com.tacautac.progression.domain.entity;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entité SuiviApprenant : source de vérité du niveau estimé d'un apprenant par langue.
 */
@Entity
@Table(name = "suivi_apprenant",
       uniqueConstraints = @UniqueConstraint(columnNames = {"apprenant_id", "langue"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SuiviApprenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "apprenant_id", nullable = false, length = 36)
    private String apprenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Langue langue;

    @Enumerated(EnumType.STRING)
    @Column(name = "niveau_cible", nullable = false, length = 2)
    private NiveauCecrl niveauCible;

    @Enumerated(EnumType.STRING)
    @Column(name = "niveau_estime", length = 2)
    private NiveauCecrl niveauEstime;

    @Column(name = "nb_seances", nullable = false)
    @Builder.Default
    private Integer nbSeances = 0;

    @Column(name = "derniere_activite")
    private LocalDateTime derniereActivite;

    @OneToMany(mappedBy = "suivi", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HistoriqueScore> historique = new ArrayList<>();

    @OneToMany(mappedBy = "suivi", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Alerte> alertes = new ArrayList<>();
}
