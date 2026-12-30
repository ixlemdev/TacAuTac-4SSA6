package com.tacautac.notification.dto;

import com.tacautac.notification.entity.RappelEntrainement;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record RappelDto(List<DayOfWeek> jours, LocalTime heure, boolean actif, LocalDateTime derniereActivite,
                        LocalDateTime dernierEnvoi) {

    public static RappelDto depuis(RappelEntrainement r) {
        return new RappelDto(r.getJours().stream().sorted().toList(), r.getHeure(), r.isActif(),
                r.getDerniereActivite(), r.getDernierEnvoi());
    }
}
