package com.tacautac.progression.repository;

import com.tacautac.progression.domain.entity.SuiviApprenant;
import com.tacautac.progression.domain.enums.Langue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SuiviApprenantRepository extends JpaRepository<SuiviApprenant, Long> {
    Optional<SuiviApprenant> findFirstByApprenantIdOrderByDerniereActiviteDesc(String apprenantId);
    Optional<SuiviApprenant> findByApprenantIdAndLangue(String apprenantId, Langue langue);
}
