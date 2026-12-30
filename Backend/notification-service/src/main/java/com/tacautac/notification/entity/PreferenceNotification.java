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
import java.util.HashSet;
import java.util.Set;

/** Sans préférences enregistrées, les valeurs par défaut s'appliquent : temps réel oui, e-mail non. */
@Entity
@Table(name = "preference_notification")
public class PreferenceNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String utilisateurId;

    @Column(nullable = false)
    private boolean emailActif = false;

    @Column(nullable = false)
    private boolean tempsReelActif = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<TypeNotification> typesDesactives = new HashSet<>();

    protected PreferenceNotification() {
    }

    public PreferenceNotification(String utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public void modifier(boolean emailActif, boolean tempsReelActif, Set<TypeNotification> typesDesactives) {
        this.emailActif = emailActif;
        this.tempsReelActif = tempsReelActif;
        this.typesDesactives.clear();
        this.typesDesactives.addAll(typesDesactives);
    }

    public boolean accepte(TypeNotification type) {
        return !typesDesactives.contains(type);
    }

    public boolean isEmailActif() {
        return emailActif;
    }

    public boolean isTempsReelActif() {
        return tempsReelActif;
    }

    public Set<TypeNotification> getTypesDesactives() {
        return typesDesactives;
    }
}
