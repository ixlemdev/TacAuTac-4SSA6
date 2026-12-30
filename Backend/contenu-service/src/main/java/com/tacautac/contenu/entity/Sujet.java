package com.tacautac.contenu.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/** Un sujet n'est jamais supprimé : MS3 et MS4 gardent son identifiant. Il est archivé (actif = false). */
@Entity
@Table(name = "sujet", indexes = @Index(name = "idx_sujet_recherche", columnList = "actif, langue, niveau"))
public class Sujet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Langue langue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeTache typeTache;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NiveauCecrl niveau;

    /** null : sujet générique, sans certification. */
    @Column(length = 60)
    private String certification;

    @Column(nullable = false, length = 2000)
    private String consigne;

    @Column(length = 4000)
    private String documentDeclencheur;

    private Integer tempsPreparationSec;

    @Column(nullable = false)
    private Integer tempsParoleSec;

    @Column(nullable = false)
    private boolean actif = true;

    /** Auteur : sub du jeton Keycloak (référence MS1). */
    @Column(length = 64)
    private String formateurId;

    @OneToMany(mappedBy = "sujet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre, id")
    private List<QuestionRelance> relances = new ArrayList<>();

    protected Sujet() {
    }

    public Sujet(String formateurId) {
        this.formateurId = formateurId;
    }

    public void modifier(String titre, Langue langue, NiveauCecrl niveau, TypeTache typeTache, String certification,
                         String consigne, String documentDeclencheur, Integer tempsPreparationSec,
                         Integer tempsParoleSec) {
        this.titre = titre;
        this.langue = langue;
        this.niveau = niveau;
        this.typeTache = typeTache;
        this.certification = certification;
        this.consigne = consigne;
        this.documentDeclencheur = documentDeclencheur;
        this.tempsPreparationSec = tempsPreparationSec;
        this.tempsParoleSec = tempsParoleSec;
    }

    public void retirerRelances() {
        relances.clear();
    }

    public void ajouterRelance(String texte, Integer ordre) {
        relances.add(new QuestionRelance(this, texte, ordre));
    }

    public void archiver() {
        this.actif = false;
    }

    public Long getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public Langue getLangue() {
        return langue;
    }

    public TypeTache getTypeTache() {
        return typeTache;
    }

    public NiveauCecrl getNiveau() {
        return niveau;
    }

    public String getCertification() {
        return certification;
    }

    public String getConsigne() {
        return consigne;
    }

    public String getDocumentDeclencheur() {
        return documentDeclencheur;
    }

    public Integer getTempsPreparationSec() {
        return tempsPreparationSec;
    }

    public Integer getTempsParoleSec() {
        return tempsParoleSec;
    }

    public boolean isActif() {
        return actif;
    }

    public String getFormateurId() {
        return formateurId;
    }

    public List<QuestionRelance> getRelances() {
        return relances;
    }
}
