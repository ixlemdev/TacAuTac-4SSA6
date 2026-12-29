package com.tacautac.examen;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

// Les résultats précoces et les publications à retenter survivent à un redémarrage.
@Entity
class MessageExamen {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    Long id;
    Long examenId;
    String topic;
    @Lob String contenu;

    protected MessageExamen() {}
    MessageExamen(Long examenId, String topic, String contenu) {
        this.examenId=examenId;
        this.topic=topic;
        this.contenu=contenu;
    }
}

interface Messages extends JpaRepository<MessageExamen,Long> {
    List<MessageExamen> findByExamenIdAndTopicNotOrderById(Long id, String topic);
    List<MessageExamen> findTop20ByTopicOrderById(String topic);
}
