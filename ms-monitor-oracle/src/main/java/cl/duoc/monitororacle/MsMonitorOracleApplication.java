package cl.duoc.monitororacle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Microservicio Monitor Oracle.
 *
 * Responsabilidades:
 * 1. Consume mensajes del topic "ubicaciones_vehiculos" -> persiste en UBICACION_EVENTO
 * 2. Consume mensajes del topic "horarios"             -> persiste en HORARIO_EVENTO
 * 3. Genera resumen diario a las 23:59                 -> persiste en RESUMEN_DIA
 * 4. Expone API REST CRUD completo para consultar los datos
 */
@EnableScheduling
@SpringBootApplication(scanBasePackages = "cl.duoc.monitororacle")
public class MsMonitorOracleApplication {
  public static void main(String[] args) {
    SpringApplication.run(MsMonitorOracleApplication.class, args);
  }
}
