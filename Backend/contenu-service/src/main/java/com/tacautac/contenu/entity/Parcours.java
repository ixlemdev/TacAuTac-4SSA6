package com.tacautac.contenu.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "parcours")
public class Parcours {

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
    private NiveauCecrl niveauCible;

    /** Créateur : sub du jeton Keycloak (référence MS1). */
    @Column(nullable = false, length = 64)
    private String formateurId;

    @OneToMany(mappedBy = "parcours", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre, id")
    private List<ModuleParcours> modules = new ArrayList<>();

    protected Parcours() {
    }

    public Parcours(String titre, Langue langue, NiveauCecrl niveauCible, String formateurId) {
        this.titre = titre;
        this.langue = langue;
        this.niveauCible = niveauCible;
        this.formateurId = formateurId;
    }

    public void modifier(String titre, Langue langue, NiveauCecrl niveauCible) {
        this.titre = titre;
        this.langue = langue;
        this.niveauCible = niveauCible;
    }

    /** Sans ordre, le module est placé à la fin. */
    public ModuleParcours ajouterModule(String titre, Integer ordre) {
        int position = ordre != null ? ordre
                : modules.stream().mapToInt(ModuleParcours::getOrdre).max().orElse(0) + 1;
        ModuleParcours module = new ModuleParcours(this, titre, position);
        modules.add(module);
        return module;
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

    public NiveauCecrl getNiveauCible() {
        return niveauCible;
    }

    public String getFormateurId() {
        return formateurId;
    }

    public List<ModuleParcours> getModules() {
        return modules;
    }
}
