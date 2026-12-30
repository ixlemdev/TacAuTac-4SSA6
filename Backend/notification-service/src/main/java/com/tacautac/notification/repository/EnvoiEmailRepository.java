package com.tacautac.notification.repository;

import com.tacautac.notification.entity.EnvoiEmail;
import com.tacautac.notification.entity.StatutEnvoi;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnvoiEmailRepository extends JpaRepository<EnvoiEmail, Long> {

    // charge aussi la notification, lue au moment de l'envoi
    @EntityGraph(attributePaths = "notification")
    List<EnvoiEmail> findTop50ByStatutOrderByIdAsc(StatutEnvoi statut);

    void deleteByNotification_Id(Long notificationId);
}
