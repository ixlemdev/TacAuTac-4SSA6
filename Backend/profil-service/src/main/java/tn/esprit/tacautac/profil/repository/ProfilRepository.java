package tn.esprit.tacautac.profil.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.tacautac.profil.entity.Profil;

public interface ProfilRepository extends JpaRepository<Profil, String> {
}
