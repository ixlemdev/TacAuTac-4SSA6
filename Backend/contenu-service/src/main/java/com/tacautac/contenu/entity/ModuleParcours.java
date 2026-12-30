package com.tacautac.contenu.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/** Nommée ModuleParcours pour éviter le conflit avec java.lang.Module. */
@Entity
@Table(name = "module_parcours")
public class ModuleParcours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parcours_id", nullable = false)
    private Parcours parcours;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false)
    private Integer ordre;

    @OneToMany(mappedBy = "module", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre, id")
    private List<Exercice> exercices = new ArrayList<>();

    protected ModuleParcours() {
    }

    ModuleParcours(Parcours parcours, String titre, Integer ordre) {
        this.parcours = parcours;
        this.titre = titre;
        this.ordre = ordre;
    }

    /** Sans ordre, le module garde sa position. */
    public void modifier(String titre, Integer ordre) {
        this.titre = titre;
        if (ordre != null) {
            this.ordre = ordre;
        }
    }

    /** Sans ordre, l'exercice est placé à la fin. */
    public Exercice ajouterExercice(Sujet sujet, String titre, Critere critereCible, Integer ordre) {
        int position = ordre != null ? ordre
                : exercices.stream().mapToInt(Exercice::getOrdre).max().orElse(0) + 1;
        Exercice exercice = new Exercice(this, sujet, titre, critereCible, position);
        exercices.add(exercice);
        return exercice;
    }

    public Long getId() {
        return id;
    }

    public Parcours getParcours() {
        return parcours;
    }

    public String getTitre() {
        return titre;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public List<Exercice> getExercices() {
        return exercices;
    }
}
