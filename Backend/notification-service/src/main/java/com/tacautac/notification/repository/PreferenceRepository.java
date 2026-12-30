package com.tacautac.notification.repository;

import com.tacautac.notification.entity.PreferenceNotification;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PreferenceRepository extends JpaRepository<PreferenceNotification, Long> {

    Optional<PreferenceNotification> findByUtilisateurId(String utilisateurId);
}
