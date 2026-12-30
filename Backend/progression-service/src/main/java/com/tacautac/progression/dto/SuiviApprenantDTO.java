package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO SuiviApprenant : niveau estimé, écart avec la cible et moyennes par critère CECRL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuiviApprenantDTO {
    private Long id;
    private String apprenantId;
    private Langue langue;
    private NiveauCecrl niveauCible;
    private NiveauCecrl niveauEstime;
    /** Écart ordinal entre niveauEstime et niveauCible (0 = atteint, négatif = en dessous). */
    private Integer ecartCible;
    /** Moyennes sur les 6 critères CECRL (prononciation, fluidite, intonation, lexique, grammaire, coherence). */
    private Map<String, Double> moyennesParCritere;
    private Integer nbSeances;
    private LocalDateTime derniereActivite;
}
