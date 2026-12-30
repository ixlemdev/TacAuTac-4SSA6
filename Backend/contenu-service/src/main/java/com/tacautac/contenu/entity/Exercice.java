package com.tacautac.contenu.entity;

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

@Entity
@Table(name = "exercice")
public class Exercice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private ModuleParcours module;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sujet_id", nullable = false)
    private Sujet sujet;

    @Column(nullable = false, length = 150)
    private String titre;

    @Enumerated(EnumType.STRING)
    private Critere critereCible;

    @Column(nullable = false)
    private Integer ordre;

    protected Exercice() {
    }

    Exercice(ModuleParcours module, Sujet sujet, String titre, Critere critereCible, Integer ordre) {
        this.module = module;
        this.sujet = sujet;
        this.titre = titre;
        this.critereCible = critereCible;
        this.ordre = ordre;
    }

    /** Sans ordre, l'exercice garde sa position. */
    public void modifier(Sujet sujet, String titre, Critere critereCible, Integer ordre) {
        this.sujet = sujet;
        this.titre = titre;
        this.critereCible = critereCible;
        if (ordre != null) {
            this.ordre = ordre;
        }
    }

    public Long getId() {
        return id;
    }

    public ModuleParcours getModule() {
        return module;
    }

    public Sujet getSujet() {
        return sujet;
    }

    public String getTitre() {
        return titre;
    }

    public Critere getCritereCible() {
        return critereCible;
    }

    public Integer getOrdre() {
        return ordre;
    }
}
