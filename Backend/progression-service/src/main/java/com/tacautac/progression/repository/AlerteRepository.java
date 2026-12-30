package com.tacautac.progression.repository;

import com.tacautac.progression.domain.entity.Alerte;
import com.tacautac.progression.domain.enums.TypeAlerte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlerteRepository extends JpaRepository<Alerte, Long> {
    List<Alerte> findBySuivi_ApprenantIdAndTraitee(String apprenantId, boolean traitee);
    List<Alerte> findBySuivi_ApprenantIdIn(List<String> apprenantIds);
    List<Alerte> findBySuivi_ApprenantIdInAndTraitee(List<String> apprenantIds, boolean traitee);
    boolean existsBySuivi_IdAndTypeAndTraitee(Long suiviId, TypeAlerte type, boolean traitee);
}
