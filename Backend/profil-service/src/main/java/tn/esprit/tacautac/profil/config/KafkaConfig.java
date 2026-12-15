package tn.esprit.tacautac.profil.config;

import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Règle du dossier technique (5.5) : un message en échec est réessayé 3 fois,
 * puis envoyé dans le topic <topic>.DLT (ici niveau.estime.maj.DLT).
 */
@Configuration
public class KafkaConfig {

    @Bean
    public KafkaTemplate<Object, Object> dltKafkaTemplate(KafkaProperties proprietes) {
        Map<Class<?>, Serializer<?>> serializers = new LinkedHashMap<>();
        serializers.put(byte[].class, new ByteArraySerializer()); // message illisible : octets d'origine
        serializers.put(Object.class, new JsonSerializer<>());    // message lu mais traitement en échec
        DefaultKafkaProducerFactory<Object, Object> factory = new DefaultKafkaProducerFactory<>(
                proprietes.buildProducerProperties(null));
        factory.setValueSerializer(new DelegatingByTypeSerializer(serializers, true));
        return new KafkaTemplate<>(factory);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> dltKafkaTemplate) {
        // nom imposé par le dossier : <topic>.DLT (Spring Kafka utiliserait sinon <topic>-dlt)
        DeadLetterPublishingRecoverer versDlt = new DeadLetterPublishingRecoverer(dltKafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));
        // 1 essai + 3 nouvelles tentatives espacées d'une seconde, puis DLT
        return new DefaultErrorHandler(versDlt, new FixedBackOff(1000L, 3L));
    }
}
