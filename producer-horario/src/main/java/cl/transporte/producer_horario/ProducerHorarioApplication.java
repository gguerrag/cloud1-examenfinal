package cl.transporte.producer_horario;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio Procesador de Horarios.
 *
 * Responsabilidades:
 * 1. Consume mensajes del topic "ubicaciones_vehiculos"
 * 2. Calcula el paradero y ETA en base a la ubicacion GPS
 * 3. Publica HorarioMsg al topic "horarios"
 * 4. Expone API REST para consulta y operaciones manuales
 */
@SpringBootApplication
public class ProducerHorarioApplication {
  public static void main(String[] args) {
    SpringApplication.run(ProducerHorarioApplication.class, args);
  }
}
