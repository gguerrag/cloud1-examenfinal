package cl.duoc.monitororacle.config;

import cl.duoc.monitororacle.model.HorarioMsg;
import cl.duoc.monitororacle.model.UbicacionMsg;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  private ObjectMapper objectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    return mapper;
  }

  // ─── Consumer para UbicacionMsg ─────────────────────────────────────────────

  @Bean
  public ConsumerFactory<String, UbicacionMsg> ubicacionConsumerFactory() {
    JsonDeserializer<UbicacionMsg> deser = new JsonDeserializer<>(UbicacionMsg.class, objectMapper());
    deser.setRemoveTypeHeaders(true);
    deser.addTrustedPackages("*");
    deser.setUseTypeMapperForKey(false);

    Map<String, Object> props = new HashMap<>();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ConsumerConfig.GROUP_ID_CONFIG, "monitor-oracle");
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true);

    return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), deser);
  }

  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, UbicacionMsg> ubicacionListenerFactory() {
    ConcurrentKafkaListenerContainerFactory<String, UbicacionMsg> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(ubicacionConsumerFactory());
    return factory;
  }

  // ─── Consumer para HorarioMsg ────────────────────────────────────────────────

  @Bean
  public ConsumerFactory<String, HorarioMsg> horarioConsumerFactory() {
    JsonDeserializer<HorarioMsg> deser = new JsonDeserializer<>(HorarioMsg.class, objectMapper());
    deser.setRemoveTypeHeaders(true);
    deser.addTrustedPackages("*");
    deser.setUseTypeMapperForKey(false);

    Map<String, Object> props = new HashMap<>();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ConsumerConfig.GROUP_ID_CONFIG, "monitor-oracle-horarios");
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true);

    return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), deser);
  }

  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, HorarioMsg> horarioListenerFactory() {
    ConcurrentKafkaListenerContainerFactory<String, HorarioMsg> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(horarioConsumerFactory());
    return factory;
  }
}
