package cl.transporte.producer_horario.config;

import cl.transporte.producer_horario.model.HorarioMsg;
import cl.transporte.producer_horario.model.UbicacionMsg;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  // ─── PRODUCER ───────────────────────────────────────────────────────────────

  @Bean
  public ProducerFactory<String, HorarioMsg> horarioProducerFactory() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());

    JsonSerializer<HorarioMsg> valueSerializer = new JsonSerializer<>(mapper);
    valueSerializer.setAddTypeInfo(false);

    Map<String, Object> props = new HashMap<>();
    props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ProducerConfig.RETRIES_CONFIG, 3);
    props.put(ProducerConfig.ACKS_CONFIG, "all");

    return new DefaultKafkaProducerFactory<>(props, new StringSerializer(), valueSerializer);
  }

  @Bean
  public KafkaTemplate<String, HorarioMsg> horarioKafkaTemplate() {
    return new KafkaTemplate<>(horarioProducerFactory());
  }

  // ─── CONSUMER ───────────────────────────────────────────────────────────────

  @Bean
  public ConsumerFactory<String, UbicacionMsg> ubicacionConsumerFactory() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());

    JsonDeserializer<UbicacionMsg> valueDeserializer = new JsonDeserializer<>(UbicacionMsg.class, mapper);
    valueDeserializer.setRemoveTypeHeaders(true);
    valueDeserializer.addTrustedPackages("*");
    valueDeserializer.setUseTypeMapperForKey(false);

    Map<String, Object> props = new HashMap<>();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ConsumerConfig.GROUP_ID_CONFIG, "procesador-horarios");
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true);

    return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), valueDeserializer);
  }

  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, UbicacionMsg> ubicacionKafkaListenerContainerFactory() {
    ConcurrentKafkaListenerContainerFactory<String, UbicacionMsg> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(ubicacionConsumerFactory());
    return factory;
  }
}
