package com.tacautac.contenu.entity;
import jakarta.persistence.*;

@Entity
@Table(name = "sujet")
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

    @Column(nullable = false, length = 2000)
    private String consigne;
    @Column(nullable = false)
    private Integer tempsParoleSec;

    @Column(nullable = false)
    private boolean actif = true;

    protected Sujet() {
    }

    public Sujet(String titre, Langue langue, TypeTache typeTache, NiveauCecrl niveau, String consigne, Integer tempsParoleSec, boolean actif) {
        this.titre = titre;
        this.langue = langue;
        this.typeTache = typeTache;
        this.niveau = niveau;
        this.consigne = consigne;
        this.tempsParoleSec = tempsParoleSec;
        this.actif = actif;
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

    public String getConsigne() {
        return consigne;
    }

    public Integer getTempsParoleSec() {
        return tempsParoleSec;
    }

    public boolean isActif() {
        return actif;
    }
    public void archiver() {
        this.actif = false;
    }
}