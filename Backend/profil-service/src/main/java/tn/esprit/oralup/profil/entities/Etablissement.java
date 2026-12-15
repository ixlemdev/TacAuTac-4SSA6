package tn.esprit.oralup.profil.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Ecole ou centre de langues. Relation 1-N avec Groupe. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Etablissement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    private String ville;

    @OneToMany(mappedBy = "etablissement")
    @JsonIgnore
    private List<Groupe> groupes = new ArrayList<>();
}
