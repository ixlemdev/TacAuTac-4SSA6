package com.tacautac.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "rappel_entrainement")
public class RappelEntrainement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String apprenantId;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> jours = new HashSet<>();

    @Column(nullable = false)
    private LocalTime heure;

    @Column(nullable = false)
    private boolean actif = true;

    private LocalDateTime derniereActivite;

    private LocalDateTime dernierEnvoi;

    // un rappel réglé sur une heure déjà passée ne part pas le jour même
    @Column(nullable = false)
    private LocalDateTime dateReglage;

    protected RappelEntrainement() {
    }

    public RappelEntrainement(String apprenantId) {
        this.apprenantId = apprenantId;
    }

    public void regler(Set<DayOfWeek> jours, LocalTime heure, boolean actif, LocalDateTime maintenant) {
        this.jours.clear();
        this.jours.addAll(jours);
        this.heure = heure;
        this.actif = actif;
        this.dateReglage = maintenant;
    }

    /** Vrai aux jours choisis, une fois l'heure passée, sans pratique ni rappel déjà envoyé ce jour-là. */
    public boolean doitPartir(LocalDateTime maintenant) {
        LocalDate aujourdhui = maintenant.toLocalDate();
        LocalDateTime prevu = aujourdhui.atTime(heure);
        return actif
                && jours.contains(maintenant.getDayOfWeek())
                && !maintenant.isBefore(prevu)
                && !dateReglage.isAfter(prevu)
                && !estLe(dernierEnvoi, aujourdhui)
                && !estLe(derniereActivite, aujourdhui);
    }

    private static boolean estLe(LocalDateTime date, LocalDate jour) {
        return date != null && date.toLocalDate().equals(jour);
    }

    public void noterActivite(LocalDateTime date) {
        derniereActivite = date;
    }

    public void noterEnvoi(LocalDateTime date) {
        dernierEnvoi = date;
    }

    public String getApprenantId() {
        return apprenantId;
    }

    public Set<DayOfWeek> getJours() {
        return jours;
    }

    public LocalTime getHeure() {
        return heure;
    }

    public boolean isActif() {
        return actif;
    }

    public LocalDateTime getDerniereActivite() {
        return derniereActivite;
    }

    public LocalDateTime getDernierEnvoi() {
        return dernierEnvoi;
    }
}
