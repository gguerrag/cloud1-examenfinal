package cl.transporte.producer_ubicacion;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.kafka.bootstrap-servers=localhost:9092",
    "app.topic.ubicaciones=ubicaciones_vehiculos",
    "producer.vehiculos=BUS-01",
    "producer.intervalo-ms=999999"
})
class ProducerUbicacionApplicationTests {
  @Test
  void contextLoads() {}
}
