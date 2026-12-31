package com.tacautac.contenu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "question_relance")
public class QuestionRelance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sujet_id", nullable = false)
    private Sujet sujet;

    @Column(nullable = false, length = 500)
    private String texte;

    @Column(nullable = false)
    private Integer ordre;

    protected QuestionRelance() {
    }

    QuestionRelance(Sujet sujet, String texte, Integer ordre) {
        this.sujet = sujet;
        this.texte = texte;
        this.ordre = ordre;
    }

    public Long getId() {
        return id;
    }

    public String getTexte() {
        return texte;
    }

    public Integer getOrdre() {
        return ordre;
    }
}
