package cl.duoc.monitororacle.service;

import cl.duoc.monitororacle.entity.HorarioEvento;
import cl.duoc.monitororacle.entity.UbicacionEvento;
import cl.duoc.monitororacle.model.HorarioMsg;
import cl.duoc.monitororacle.model.UbicacionMsg;
import cl.duoc.monitororacle.repo.HorarioRepo;
import cl.duoc.monitororacle.repo.UbicacionRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class MonitorKafkaListener {

  private static final Logger log = LoggerFactory.getLogger(MonitorKafkaListener.class);

  private final UbicacionRepo ubicacionRepo;
  private final HorarioRepo horarioRepo;

  public MonitorKafkaListener(UbicacionRepo ubicacionRepo, HorarioRepo horarioRepo) {
    this.ubicacionRepo = ubicacionRepo;
    this.horarioRepo = horarioRepo;
  }

  @KafkaListener(
      topics = "${app.topic.ubicaciones}",
      groupId = "monitor-oracle",
      containerFactory = "ubicacionListenerFactory"
  )
  public void onUbicacion(UbicacionMsg msg) {
    if (msg == null || msg.vehiculoId() == null) return;
    Instant ts = msg.timestamp() != null ? msg.timestamp() : Instant.now();
    try {
      ubicacionRepo.save(new UbicacionEvento(msg.vehiculoId(), msg.lat(), msg.lng(), ts));
      log.debug("[MONITOR] Ubicacion guardada: {} lat={} lng={}", msg.vehiculoId(), msg.lat(), msg.lng());
    } catch (Exception e) {
      log.error("[MONITOR] Error guardando ubicacion de {}: {}", msg.vehiculoId(), e.getMessage());
    }
  }

  @KafkaListener(
      topics = "${app.topic.horarios}",
      groupId = "monitor-oracle-horarios",
      containerFactory = "horarioListenerFactory"
  )
  public void onHorario(HorarioMsg msg) {
    if (msg == null || msg.vehiculoId() == null) return;
    Instant ts = msg.timestamp() != null ? msg.timestamp() : Instant.now();
    try {
      horarioRepo.save(new HorarioEvento(msg.vehiculoId(), msg.paradero(), msg.etaMinutos(), ts));
      log.debug("[MONITOR] Horario guardado: {} paradero={} eta={}min",
          msg.vehiculoId(), msg.paradero(), msg.etaMinutos());
    } catch (Exception e) {
      log.error("[MONITOR] Error guardando horario de {}: {}", msg.vehiculoId(), e.getMessage());
    }
  }
}
