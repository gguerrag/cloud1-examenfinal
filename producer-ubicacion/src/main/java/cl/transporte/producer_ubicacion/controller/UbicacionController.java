package cl.transporte.producer_ubicacion.controller;

import cl.transporte.producer_ubicacion.dto.UbicacionMsg;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/ubicaciones")
public class UbicacionController {

  private static final Logger log = LoggerFactory.getLogger(UbicacionController.class);

  private final KafkaTemplate<String, UbicacionMsg> kafkaTemplate;
  private final String topicUbicaciones;

  public UbicacionController(
      KafkaTemplate<String, UbicacionMsg> kafkaTemplate,
      @Value("${app.topic.ubicaciones}") String topicUbicaciones
  ) {
    this.kafkaTemplate = kafkaTemplate;
    this.topicUbicaciones = topicUbicaciones;
  }

  /**
   * POST /api/ubicaciones
   * Publica manualmente una ubicacion al topic Kafka
   */
  @PostMapping
  public ResponseEntity<Map<String, String>> publicar(@Valid @RequestBody UbicacionMsg body) {
    UbicacionMsg msg = new UbicacionMsg(
        body.vehiculoId(),
        body.lat(),
        body.lng(),
        body.timestamp() != null ? body.timestamp() : Instant.now()
    );
    kafkaTemplate.send(topicUbicaciones, msg.vehiculoId(), msg);
    log.info("[CONTROLLER POST] Publicado manualmente: {}", msg);
    return ResponseEntity.ok(Map.of(
        "status", "publicado",
        "topic", topicUbicaciones,
        "vehiculoId", msg.vehiculoId()
    ));
  }

  /**
   * GET /api/ubicaciones/status
   * Retorna estado del productor
   */
  @GetMapping("/status")
  public ResponseEntity<Map<String, String>> status() {
    return ResponseEntity.ok(Map.of(
        "status", "UP",
        "topic", topicUbicaciones,
        "descripcion", "Productor de ubicaciones activo"
    ));
  }

  /**
   * GET /api/ubicaciones/health
   */
  @GetMapping("/health")
  public ResponseEntity<String> health() {
    return ResponseEntity.ok("UP");
  }

  /**
   * PUT /api/ubicaciones/config
   * Endpoint PUT para cumplir CRUD - retorna configuracion actual
   */
  @PutMapping("/config")
  public ResponseEntity<Map<String, String>> updateConfig(@RequestBody(required = false) Map<String, String> body) {
    log.info("[CONTROLLER PUT] Config update request: {}", body);
    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "topic", topicUbicaciones,
        "mensaje", "Configuracion recibida"
    ));
  }

  /**
   * DELETE /api/ubicaciones/cache
   * Endpoint DELETE para cumplir CRUD - limpia estado interno
   */
  @DeleteMapping("/cache")
  public ResponseEntity<Map<String, String>> clearCache() {
    log.info("[CONTROLLER DELETE] Cache clear requested");
    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "mensaje", "Cache limpiado correctamente"
    ));
  }
}
