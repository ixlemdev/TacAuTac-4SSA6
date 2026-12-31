package com.tacautac.progression.repository;

import com.tacautac.progression.domain.entity.HistoriqueScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface HistoriqueScoreRepository extends JpaRepository<HistoriqueScore, Long> {
    List<HistoriqueScore> findBySuivi_ApprenantIdOrderByDateDesc(String apprenantId);
    List<HistoriqueScore> findBySuivi_ApprenantIdAndDateBetweenOrderByDateDesc(
            String apprenantId, LocalDateTime debut, LocalDateTime fin);
    List<HistoriqueScore> findBySuivi_IdOrderByDateDesc(Long suiviId);
    Optional<HistoriqueScore> findByAnalyseId(String analyseId);

    List<HistoriqueScore> findByEnregistrementId(Long enregistrementId);
}
