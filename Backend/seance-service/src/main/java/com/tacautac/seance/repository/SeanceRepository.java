package com.tacautac.seance.repository;

import com.tacautac.seance.entity.SeanceEntrainement;
import com.tacautac.seance.entity.StatutSeance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    Page<SeanceEntrainement> rechercher(String apprenantId, Long sujetId, StatutSeance statut, Pageable page);

    boolean existsByApprenantIdAndSujetIdAndStatut(String apprenantId, Long sujetId, StatutSeance statut);
}
