package com.tacautac.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/** La contrainte unique empêche de créer deux notifications pour le même événement Kafka. */
@Entity
@Table(name = "notification", uniqueConstraints =
        @UniqueConstraint(name = "uk_notification_evenement", columnNames = {"destinataire_id", "evenement_source"}))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "destinataire_id", nullable = false)
    private String destinataireId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeNotification type;

    @Column(nullable = false, length = 120)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String message;

    private String lien;

    // <topic>:<id de l'événement>
    @Column(name = "evenement_source", nullable = false)
    private String evenementSource;

    @Column(nullable = false)
    private boolean lue;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    private LocalDateTime dateLecture;

    protected Notification() {
    }

    public Notification(String destinataireId, TypeNotification type, String titre, String message, String lien,
                        String evenementSource) {
        this.destinataireId = destinataireId;
        this.type = type;
        this.titre = titre;
        this.message = message;
        this.lien = lien;
        this.evenementSource = evenementSource;
        this.lue = false;
        this.dateCreation = LocalDateTime.now();
    }

    public void marquerLue() {
        if (!lue) {
            lue = true;
            dateLecture = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getDestinataireId() {
        return destinataireId;
    }

    public TypeNotification getType() {
        return type;
    }

    public String getTitre() {
        return titre;
    }

    public String getMessage() {
        return message;
    }

    public String getLien() {
        return lien;
    }

    public String getEvenementSource() {
        return evenementSource;
    }

    public boolean isLue() {
        return lue;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public LocalDateTime getDateLecture() {
        return dateLecture;
    }
}
