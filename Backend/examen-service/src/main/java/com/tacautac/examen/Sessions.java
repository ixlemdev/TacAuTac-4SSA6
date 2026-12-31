package com.tacautac.examen;

import com.tacautac.examen.entity.*;
import com.tacautac.examen.enums.StatutExamen;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;

interface Sessions extends JpaRepository<SessionExamen,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SessionExamen> findLockedById(Long id);
    Page<SessionExamen> findAllByOrderByIdDesc(Pageable page);
    Page<SessionExamen> findByStatutOrderByIdDesc(StatutExamen statut, Pageable page);
    Page<SessionExamen> findByApprenantIdOrderByIdDesc(String id, Pageable page);
    Page<SessionExamen> findByApprenantIdAndStatutOrderByIdDesc(String id, StatutExamen statut, Pageable page);
}

interface Parties extends JpaRepository<PartieEpreuve,Long> {
    List<PartieEpreuve> findBySessionExamenIdOrderByOrdre(Long id);
    boolean existsByAnalyseId(String id);
}

interface Attestations extends JpaRepository<Attestation,Long> {
    Optional<Attestation> findByCodeVerification(String code);
    Optional<Attestation> findBySessionExamenId(Long id);
}
