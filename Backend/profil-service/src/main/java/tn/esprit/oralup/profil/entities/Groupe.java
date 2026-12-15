package tn.esprit.oralup.profil.entities;

import tn.esprit.oralup.profil.enums.Langue;
import tn.esprit.oralup.profil.enums.NiveauCECRL;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

/** Groupe d'apprenants suivi par un formateur. Relation N-N avec Profil. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Groupe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Enumerated(EnumType.STRING)
    private Langue langue;

    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveau;

    /** Id du Profil du formateur responsable. */
    private Long formateurId;

    @ManyToMany
    @JoinTable(name = "groupe_membres",
            joinColumns = @JoinColumn(name = "groupe_id"),
            inverseJoinColumns = @JoinColumn(name = "profil_id"))
    @JsonIgnore
    private Set<Profil> membres = new HashSet<>();

    @ManyToOne
    @JsonIgnore
    private Etablissement etablissement;
}
