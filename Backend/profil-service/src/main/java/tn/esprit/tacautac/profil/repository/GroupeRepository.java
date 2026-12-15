package tn.esprit.tacautac.profil.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.tacautac.profil.entity.Groupe;

import java.util.List;

public interface GroupeRepository extends JpaRepository<Groupe, Long> {

    List<Groupe> findByEtablissementId(Long etablissementId);

    List<Groupe> findByFormateurId(String formateurId);

    List<Groupe> findByMembres_Id(String membreId);

    List<Groupe> findByFormateurIdAndMembres_Id(String formateurId, String membreId);
}
