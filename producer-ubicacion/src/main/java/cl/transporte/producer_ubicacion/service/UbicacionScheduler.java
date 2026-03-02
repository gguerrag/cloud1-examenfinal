package cl.transporte.producer_ubicacion.service;

import cl.transporte.producer_ubicacion.dto.UbicacionMsg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Random;

@Service
public class UbicacionScheduler {

  private static final Logger log = LoggerFactory.getLogger(UbicacionScheduler.class);

  private final KafkaTemplate<String, UbicacionMsg> kafkaTemplate;
  private final String topicUbicaciones;
  private final List<String> vehiculos;
  private final Random random = new Random();

  // Paraderos reales de Santiago simulados
  private static final double[][] PUNTOS_RUTA = {
      {-33.4372, -70.6506}, // Baquedano
      {-33.4431, -70.6553}, // Santa Isabel
      {-33.4489, -70.6593}, // Manuel Montt
      {-33.4512, -70.6641}, // Pedro de Valdivia
      {-33.4534, -70.6689}, // Los Leones
      {-33.4560, -70.6730}, // Tobalaba
      {-33.4589, -70.6778}, // El Golf
      {-33.4612, -70.6820}, // Alcantara
  };

  public UbicacionScheduler(
      KafkaTemplate<String, UbicacionMsg> kafkaTemplate,
      @Value("${app.topic.ubicaciones}") String topicUbicaciones,
      @Value("${producer.vehiculos}") String vehiculosCsv
  ) {
    this.kafkaTemplate = kafkaTemplate;
    this.topicUbicaciones = topicUbicaciones;
    this.vehiculos = List.of(vehiculosCsv.split(","));
  }

  // Publica cada 10 segundos segun requerimiento de la actividad
  @Scheduled(fixedRateString = "${producer.intervalo-ms:10000}")
  public void publishUbicaciones() {
    for (String vehiculoId : vehiculos) {
      // Simular movimiento sobre puntos de ruta con variacion minima
      double[] puntoBase = PUNTOS_RUTA[random.nextInt(PUNTOS_RUTA.length)];
      double lat = puntoBase[0] + (random.nextDouble() - 0.5) * 0.002;
      double lng = puntoBase[1] + (random.nextDouble() - 0.5) * 0.002;

      UbicacionMsg msg = new UbicacionMsg(vehiculoId, lat, lng, Instant.now());
      kafkaTemplate.send(topicUbicaciones, vehiculoId, msg)
          .whenComplete((result, ex) -> {
            if (ex == null) {
              log.info("[PRODUCER] {} -> lat={} lng={} topic={}",
                  vehiculoId, String.format("%.6f", lat), String.format("%.6f", lng), topicUbicaciones);
            } else {
              log.error("[PRODUCER] Error publicando ubicacion de {}: {}", vehiculoId, ex.getMessage());
            }
          });
    }
  }
}
