package cl.duoc.monitororacle;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.kafka.bootstrap-servers=localhost:9092",
    "spring.datasource.url=jdbc:h2:mem:testdb",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "ORACLE_USER=test",
    "ORACLE_PASSWORD=test",
    "ORACLE_SERVICE=test",
    "app.topic.ubicaciones=ubicaciones_vehiculos",
    "app.topic.horarios=horarios"
})
class MsMonitorOracleApplicationTests {
  @Test
  void contextLoads() {}
}
