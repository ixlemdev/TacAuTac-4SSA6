package tn.esprit.oralup.profil.repositories;

import tn.esprit.oralup.profil.entities.Groupe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupeRepository extends JpaRepository<Groupe, Long> {

    List<Groupe> findByFormateurId(Long formateurId);
}
