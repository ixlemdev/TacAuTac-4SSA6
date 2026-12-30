package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ParcoursRequest(@NotBlank @Size(max = 150) String titre, @NotNull Langue langue,
                              @NotNull NiveauCecrl niveauCible) {
}
