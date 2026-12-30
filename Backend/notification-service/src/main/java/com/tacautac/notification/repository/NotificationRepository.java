package com.tacautac.notification.repository;

import com.tacautac.notification.entity.Notification;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByDestinataireIdAndEvenementSource(String destinataireId, String evenementSource);

    List<Notification> findByDestinataireIdOrderByDateCreationDescIdDesc(String destinataireId, Pageable page);

    List<Notification> findByDestinataireIdAndLueOrderByDateCreationDescIdDesc(String destinataireId, boolean lue,
                                                                              Pageable page);

    List<Notification> findByDestinataireIdAndLueFalse(String destinataireId);

    long countByDestinataireIdAndLueFalse(String destinataireId);
}
