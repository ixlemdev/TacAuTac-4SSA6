package com.tacautac.notification.repository;

import com.tacautac.notification.entity.RappelEntrainement;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RappelRepository extends JpaRepository<RappelEntrainement, Long> {

    Optional<RappelEntrainement> findByApprenantId(String apprenantId);

    List<RappelEntrainement> findByActifTrue();
}
