package tn.esprit.oralup.profil.repositories;

import tn.esprit.oralup.profil.entities.Profil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfilRepository extends JpaRepository<Profil, Long> {

    Optional<Profil> findByKeycloakId(String keycloakId);

    boolean existsByEmail(String email);
}
