package com.tacautac.seance.repository;

import com.tacautac.seance.entity.Enregistrement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tacautac.seance.entity.StatutAnalyse;

public interface EnregistrementRepository extends JpaRepository<Enregistrement, Long> {

    List<Enregistrement> findBySeance_IdOrderByDateDepotAsc(Long seanceId);
    boolean existsBySeance_IdAndStatutAnalyse(Long seanceId, StatutAnalyse statutAnalyse);
    void deleteBySeance_Id(Long seanceId);
    boolean existsBySeance_Id(Long seanceId);
}
