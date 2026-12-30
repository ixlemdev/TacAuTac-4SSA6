package com.tacautac.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** E-mail à envoyer, enregistré dans la même transaction que la notification : il ne peut pas être perdu. */
@Entity
@Table(name = "envoi_email")
public class EnvoiEmail {

    public static final int TENTATIVES_MAX = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutEnvoi statut = StatutEnvoi.EN_ATTENTE;

    @Column(nullable = false)
    private int tentatives;

    private LocalDateTime dernierEssai;

    @Column(length = 500)
    private String erreur;

    protected EnvoiEmail() {
    }

    public EnvoiEmail(Notification notification) {
        this.notification = notification;
    }

    public void reussir() {
        essayer(null);
        statut = StatutEnvoi.ENVOYE;
    }

    /** Serveur de mail en panne : abandon après 3 tentatives. */
    public void rater(String raison) {
        essayer(raison);
        if (tentatives >= TENTATIVES_MAX) {
            statut = StatutEnvoi.ECHEC;
        }
    }

    /** Inutile de réessayer : l'utilisateur n'a pas d'adresse. */
    public void abandonner(String raison) {
        essayer(raison);
        statut = StatutEnvoi.ECHEC;
    }

    /** MS1 en panne : l'envoi n'a pas été tenté, il reste en attente. */
    public void reporter(String raison) {
        dernierEssai = LocalDateTime.now();
        erreur = couper(raison);
    }

    private void essayer(String raison) {
        tentatives++;
        dernierEssai = LocalDateTime.now();
        erreur = couper(raison);
    }

    private static String couper(String texte) {
        return texte == null || texte.length() <= 500 ? texte : texte.substring(0, 500);
    }

    public Long getId() {
        return id;
    }

    public Notification getNotification() {
        return notification;
    }

    public StatutEnvoi getStatut() {
        return statut;
    }

    public int getTentatives() {
        return tentatives;
    }

    public LocalDateTime getDernierEssai() {
        return dernierEssai;
    }

    public String getErreur() {
        return erreur;
    }
}
