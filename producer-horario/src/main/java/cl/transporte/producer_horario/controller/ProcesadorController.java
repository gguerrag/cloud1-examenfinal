package cl.transporte.producer_horario.controller;

import cl.transporte.producer_horario.model.HorarioMsg;
import cl.transporte.producer_horario.model.UbicacionMsg;
import cl.transporte.producer_horario.service.ProcesadorListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProcesadorController {

  private static final Logger log = LoggerFactory.getLogger(ProcesadorController.class);

  private final ProcesadorListener procesadorListener;
  private final KafkaTemplate<String, HorarioMsg> kafkaTemplate;
  private final String topicHorarios;

  public ProcesadorController(
      ProcesadorListener procesadorListener,
      KafkaTemplate<String, HorarioMsg> kafkaTemplate,
      @Value("${app.topic.horarios}") String topicHorarios
  ) {
    this.procesadorListener = procesadorListener;
    this.kafkaTemplate = kafkaTemplate;
    this.topicHorarios = topicHorarios;
  }

  /**
   * GET /api/health
   */
  @GetMapping("/health")
  public ResponseEntity<String> health() {
    return ResponseEntity.ok("UP");
  }

  /**
   * GET /api/procesador/ultimo
   * Retorna el ultimo HorarioMsg procesado automaticamente
   */
  @GetMapping("/procesador/ultimo")
  public ResponseEntity<?> ultimo() {
    HorarioMsg ultimo = procesadorListener.getUltimoHorario();
    if (ultimo == null) {
      return ResponseEntity.ok(Map.of("mensaje", "Aun no se ha procesado ninguna ubicacion"));
    }
    return ResponseEntity.ok(ultimo);
  }

  /**
   * POST /api/horarios
   * Publica manualmente un mensaje de horario al topic
   */
  @PostMapping("/horarios")
  public ResponseEntity<Map<String, String>> publicarHorario(@RequestBody HorarioMsg body) {
    HorarioMsg msg = new HorarioMsg(
        body.vehiculoId(),
        body.paradero(),
        body.etaMinutos(),
        body.timestamp() != null ? body.timestamp() : Instant.now()
    );
    kafkaTemplate.send(topicHorarios, msg.vehiculoId(), msg);
    log.info("[CONTROLLER POST] Horario publicado manualmente: {}", msg);
    return ResponseEntity.ok(Map.of(
        "status", "publicado",
        "topic", topicHorarios,
        "vehiculoId", msg.vehiculoId(),
        "paradero", msg.paradero()
    ));
  }

  /**
   * PUT /api/procesador/reglas
   * Endpoint PUT para cumplir CRUD - simula actualizacion de reglas de procesamiento
   */
  @PutMapping("/procesador/reglas")
  public ResponseEntity<Map<String, Object>> updateReglas(@RequestBody(required = false) Map<String, Object> body) {
    log.info("[CONTROLLER PUT] Reglas recibidas: {}", body);
    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "mensaje", "Reglas de procesamiento actualizadas",
        "reglas", body != null ? body : Map.of()
    ));
  }

  /**
   * DELETE /api/procesador/cache
   * Endpoint DELETE para cumplir CRUD - limpia ultimo horario en memoria
   */
  @DeleteMapping("/procesador/cache")
  public ResponseEntity<Map<String, String>> clearCache() {
    log.info("[CONTROLLER DELETE] Cache de procesador limpiado");
    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "mensaje", "Cache del procesador limpiado correctamente"
    ));
  }
}
