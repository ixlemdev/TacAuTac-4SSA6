package tn.esprit.tacautac.profil.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "profil")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Profil {

    /** sub Keycloak : identifiant commun à tous les services. */
    @Id
    @Column(length = 64)
    private String id;

    private String nom;
    private String prenom;
    private String email;

    /** Copie du rôle Keycloak. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoleMetier role;

    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private Langue langueCible;

    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private NiveauCecrl niveauCible;

    /** Copie locale du niveau estimé par MS5 (topic niveau.estime.maj). */
    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private NiveauCecrl niveauActuel;

    @Column(length = 60)
    private String certificationVisee;

    @Column(nullable = false)
    private boolean consentementVocal;

    private LocalDateTime dateConsentement;
}
