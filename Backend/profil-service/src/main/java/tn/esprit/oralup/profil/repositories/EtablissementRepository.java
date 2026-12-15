package tn.esprit.oralup.profil.repositories;

import tn.esprit.oralup.profil.entities.Etablissement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtablissementRepository extends JpaRepository<Etablissement, Long> {
}
