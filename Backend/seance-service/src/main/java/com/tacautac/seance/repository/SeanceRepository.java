package com.tacautac.seance.repository;

import com.tacautac.seance.entity.SeanceEntrainement;
import com.tacautac.seance.entity.StatutSeance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SeanceRepository extends JpaRepository<SeanceEntrainement, Long> {

    /** Les trois filtres sont facultatifs : un filtre null est ignoré. */
    @Query("""
            select s from SeanceEntrainement s
            where (:apprenantId is null or s.apprenantId = :apprenantId)
              and (:sujetId is null or s.sujetId = :sujetId)
              and (:statut is null or s.statut = :statut)
            order by s.dateDebut desc""")
    List<SeanceEntrainement> rechercher(String apprenantId, Long sujetId, StatutSeance statut);

    boolean existsByApprenantIdAndSujetIdAndStatut(String apprenantId, Long sujetId, StatutSeance statut);
}
