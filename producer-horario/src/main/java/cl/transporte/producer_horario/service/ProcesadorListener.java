package cl.transporte.producer_horario.service;

import cl.transporte.producer_horario.model.HorarioMsg;
import cl.transporte.producer_horario.model.UbicacionMsg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Consumidor del topic "ubicaciones_vehiculos".
 * Calcula el paradero y ETA en base a coordenadas GPS
 * y publica el resultado en el topic "horarios".
 */
@Service
public class ProcesadorListener {

  private static final Logger log = LoggerFactory.getLogger(ProcesadorListener.class);

  private final KafkaTemplate<String, HorarioMsg> kafkaTemplate;
  private final String topicHorarios;

  // Ultimo mensaje procesado (para consulta via REST)
  private volatile HorarioMsg ultimoHorario;

  public ProcesadorListener(
      KafkaTemplate<String, HorarioMsg> kafkaTemplate,
      @Value("${app.topic.horarios}") String topicHorarios
  ) {
    this.kafkaTemplate = kafkaTemplate;
    this.topicHorarios = topicHorarios;
  }

  @KafkaListener(
      topics = "${app.topic.ubicaciones}",
      groupId = "procesador-horarios",
      containerFactory = "ubicacionKafkaListenerContainerFactory"
  )
  public void onUbicacion(UbicacionMsg ubicacion) {
    if (ubicacion == null || ubicacion.vehiculoId() == null) {
      log.warn("[PROCESADOR] Mensaje nulo o sin vehiculoId, ignorado");
      return;
    }

    String paradero = calcularParadero(ubicacion.lat(), ubicacion.lng());
    int eta = calcularEta(ubicacion.lat(), ubicacion.lng());

    HorarioMsg horario = new HorarioMsg(
        ubicacion.vehiculoId(),
        paradero,
        eta,
        ubicacion.timestamp() != null ? ubicacion.timestamp() : Instant.now()
    );

    ultimoHorario = horario;

    kafkaTemplate.send(topicHorarios, horario.vehiculoId(), horario)
        .whenComplete((result, ex) -> {
          if (ex == null) {
            log.info("[PROCESADOR] {} -> paradero={} eta={}min topic={}",
                horario.vehiculoId(), horario.paradero(), horario.etaMinutos(), topicHorarios);
          } else {
            log.error("[PROCESADOR] Error publicando horario de {}: {}",
                horario.vehiculoId(), ex.getMessage());
          }
        });
  }

  /**
   * Determina el paradero mas cercano segun coordenadas GPS.
   * Divide Santiago en zonas geograficas reales.
   */
  private String calcularParadero(double lat, double lng) {
    // Zona Norte (sobre Baquedano)
    if (lat < -33.438) {
      if (lng < -70.657) return "PAR-BAQUEDANO";
      return "PAR-SANTA-ISABEL";
    }
    // Zona Centro
    if (lat < -33.450) {
      if (lng < -70.660) return "PAR-MANUEL-MONTT";
      if (lng < -70.665) return "PAR-PEDRO-VALDIVIA";
      return "PAR-LOS-LEONES";
    }
    // Zona Sur
    if (lat < -33.458) {
      if (lng < -70.672) return "PAR-TOBALABA";
      return "PAR-EL-GOLF";
    }
    return "PAR-ALCANTARA";
  }

  /**
   * Calcula ETA en minutos basado en distancia a un punto central de referencia.
   * Rango: 1 a 15 minutos.
   */
  private int calcularEta(double lat, double lng) {
    // Punto de referencia: centro de la ruta
    double refLat = -33.450;
    double refLng = -70.665;
    double distancia = Math.sqrt(
        Math.pow((lat - refLat) * 111.0, 2) +   // grados a km aprox
        Math.pow((lng - refLng) * 85.0, 2)
    );
    // 3 km/min velocidad promedio urbana -> distancia / 3 = minutos
    int eta = (int) Math.round(distancia / 3.0 * 10);
    return Math.max(1, Math.min(15, eta));
  }

  public HorarioMsg getUltimoHorario() {
    return ultimoHorario;
  }
}
