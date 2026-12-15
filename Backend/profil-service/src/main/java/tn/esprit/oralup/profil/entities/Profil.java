package tn.esprit.oralup.profil.entities;

import tn.esprit.oralup.profil.enums.Langue;
import tn.esprit.oralup.profil.enums.NiveauCECRL;
import tn.esprit.oralup.profil.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Donnees metier d'un utilisateur. L'authentification (login, mot de passe)
 * reste dans Keycloak : on ne garde ici que l'identifiant Keycloak (claim "sub").
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Profil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String keycloakId;

    private String nom;
    private String prenom;

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private Langue langueCible;

    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauActuel;

    @Enumerated(EnumType.STRING)
    private NiveauCECRL niveauCible;

    /** Ex. "DELF_B2", "IELTS". */
    private String certificationVisee;

    /** Aucune voix n'est enregistree sans ce consentement. */
    private boolean consentementVocal;

    private LocalDate dateInscription;

    @ManyToMany(mappedBy = "membres")
    private Set<Groupe> groupes = new HashSet<>();
}
