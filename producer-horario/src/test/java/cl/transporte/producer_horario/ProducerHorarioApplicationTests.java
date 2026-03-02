package cl.transporte.producer_horario;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.kafka.bootstrap-servers=localhost:9092",
    "app.topic.ubicaciones=ubicaciones_vehiculos",
    "app.topic.horarios=horarios"
})
class ProducerHorarioApplicationTests {
  @Test
  void contextLoads() {}
}
