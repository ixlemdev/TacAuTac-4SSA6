package tn.esprit.tacautac.profil.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.tacautac.profil.entity.Profil;
import tn.esprit.tacautac.profil.entity.RoleMetier;

import java.util.List;

public interface ProfilRepository extends JpaRepository<Profil, String> {

    List<Profil> findByRole(RoleMetier role);
}
