package tn.esprit.tacautac.profil.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.tacautac.profil.entity.Etablissement;

public interface EtablissementRepository extends JpaRepository<Etablissement, Long> {
}
