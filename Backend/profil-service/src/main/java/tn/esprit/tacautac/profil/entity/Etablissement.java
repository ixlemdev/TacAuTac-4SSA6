package tn.esprit.tacautac.profil.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "etablissement")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Etablissement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(nullable = false, length = 80)
    private String ville;
}
