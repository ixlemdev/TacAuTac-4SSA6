package tn.esprit.tacautac.profil.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "groupe")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Groupe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Langue langue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private NiveauCecrl niveau;

    /** id d'un Profil de rôle FORMATEUR. */
    @Column(nullable = false, length = 64)
    private String formateurId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "etablissement_id")
    private Etablissement etablissement;

    @ManyToMany
    @JoinTable(name = "groupe_membre",
            joinColumns = @JoinColumn(name = "groupe_id"),
            inverseJoinColumns = @JoinColumn(name = "profil_id"))
    @Builder.Default
    private Set<Profil> membres = new HashSet<>();

    public boolean contient(String profilId) {
        return membres.stream().anyMatch(p -> p.getId().equals(profilId));
    }

    public void ajouterMembre(Profil profil) {
        membres.add(profil);
    }

    public boolean retirerMembre(String profilId) {
        return membres.removeIf(p -> p.getId().equals(profilId));
    }
}
