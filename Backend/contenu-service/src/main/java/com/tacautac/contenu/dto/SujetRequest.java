package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.TypeTache;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Création ou modification d'un sujet. L'auteur n'y figure pas : il vient du jeton. */
public record SujetRequest(@NotBlank @Size(max = 150) String titre,
                           @NotNull Langue langue,
                           @NotNull NiveauCecrl niveau,
                           @NotNull TypeTache typeTache,
                           @Size(max = 60) String certification,
                           @NotBlank @Size(max = 2000) String consigne,
                           @Size(max = 4000) String documentDeclencheur,
                           @Min(0) @Max(1800) Integer tempsPreparationSec,
                           @NotNull @Min(10) @Max(60) Integer tempsParoleSec,
                           List<@NotNull @Valid RelanceRequest> relances) {
}
