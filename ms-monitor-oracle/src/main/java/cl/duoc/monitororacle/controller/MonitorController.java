package cl.duoc.monitororacle.controller;

import cl.duoc.monitororacle.dto.ReporteDTO;
import cl.duoc.monitororacle.entity.HorarioEvento;
import cl.duoc.monitororacle.entity.ResumenDia;
import cl.duoc.monitororacle.entity.UbicacionEvento;
import cl.duoc.monitororacle.repo.HorarioRepo;
import cl.duoc.monitororacle.repo.ResumenRepo;
import cl.duoc.monitororacle.repo.UbicacionRepo;
import cl.duoc.monitororacle.service.ReporteService;
import cl.duoc.monitororacle.service.ResumenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class MonitorController {

  private static final Logger log = LoggerFactory.getLogger(MonitorController.class);

  private final UbicacionRepo ubicacionRepo;
  private final HorarioRepo horarioRepo;
  private final ResumenRepo resumenRepo;
  private final ResumenService resumenService;
  private final ReporteService reporteService;

  public MonitorController(
      UbicacionRepo ubicacionRepo,
      HorarioRepo horarioRepo,
      ResumenRepo resumenRepo,
      ResumenService resumenService,
      ReporteService reporteService
  ) {
    this.ubicacionRepo = ubicacionRepo;
    this.horarioRepo = horarioRepo;
    this.resumenRepo = resumenRepo;
    this.resumenService = resumenService;
    this.reporteService = reporteService;
  }

  // ─── HEALTH ──────────────────────────────────────────────────────────────────

  @GetMapping("/health")
  public ResponseEntity<String> health() {
    return ResponseEntity.ok("UP");
  }

  // ─── UBICACIONES ─────────────────────────────────────────────────────────────

  /**
   * GET /api/ubicaciones?vehiculoId=BUS-01&fecha=2026-03-01
   * Retorna todas las ubicaciones registradas de un vehiculo en una fecha.
   */
  @GetMapping("/ubicaciones")
  public ResponseEntity<List<UbicacionEvento>> getUbicaciones(
      @RequestParam String vehiculoId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
  ) {
    ZoneId zone = ZoneId.of("America/Santiago");
    Instant start = fecha.atStartOfDay(zone).toInstant();
    Instant end   = fecha.plusDays(1).atStartOfDay(zone).toInstant();
    List<UbicacionEvento> resultado =
        ubicacionRepo.findByVehiculoIdAndTsEventoBetween(vehiculoId, start, end);
    log.info("[GET] Ubicaciones vehiculo={} fecha={} -> {} registros",
        vehiculoId, fecha, resultado.size());
    return ResponseEntity.ok(resultado);
  }

  // ─── HORARIOS ────────────────────────────────────────────────────────────────

  /**
   * GET /api/horarios?vehiculoId=BUS-01&fecha=2026-03-01
   * Retorna todos los horarios calculados de un vehiculo en una fecha.
   */
  @GetMapping("/horarios")
  public ResponseEntity<List<HorarioEvento>> getHorarios(
      @RequestParam String vehiculoId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
  ) {
    ZoneId zone = ZoneId.of("America/Santiago");
    Instant start = fecha.atStartOfDay(zone).toInstant();
    Instant end   = fecha.plusDays(1).atStartOfDay(zone).toInstant();
    List<HorarioEvento> resultado =
        horarioRepo.findByVehiculoIdAndTsEventoBetween(vehiculoId, start, end);
    log.info("[GET] Horarios vehiculo={} fecha={} -> {} registros",
        vehiculoId, fecha, resultado.size());
    return ResponseEntity.ok(resultado);
  }

  // ─── RESUMEN ─────────────────────────────────────────────────────────────────

  /**
   * GET /api/resumen?fecha=2026-03-01
   * Retorna el resumen diario persistido en Oracle para la fecha dada.
   */
  @GetMapping("/resumen")
  public ResponseEntity<List<ResumenDia>> getResumen(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
  ) {
    return ResponseEntity.ok(resumenRepo.findByFecha(fecha));
  }

  /**
   * POST /api/resumen/generar?fecha=2026-03-01
   * Genera y persiste el resumen del dia manualmente (sin esperar las 23:59).
   */
  @PostMapping("/resumen/generar")
  public ResponseEntity<List<ResumenDia>> generarResumen(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
  ) {
    log.info("[POST] Generando resumen para fecha={}", fecha);
    return ResponseEntity.ok(resumenService.generarResumen(fecha));
  }

  // ─── REPORTE JSON ────────────────────────────────────────────────────────────

  /**
   * GET /api/reporte?fecha=2026-03-01
   *
   * Genera y devuelve el reporte completo del dia en formato JSON con Jackson.
   *
   * Estructura del reporte:
   * {
   *   "reporte": "Reporte de Monitoreo de Transporte Publico",
   *   "generadoEn": "2026-03-01T23:59:00Z",
   *   "fecha": "2026-03-01",
   *   "resumenGeneral": {
   *     "totalVehiculos": 3,
   *     "totalUbicacionesRegistradas": 2160,
   *     "totalHorariosCalculados": 2160,
   *     "paraderosUnicos": ["PAR-BAQUEDANO", "PAR-EL-GOLF", ...]
   *   },
   *   "vehiculos": [
   *     {
   *       "vehiculoId": "BUS-01",
   *       "totalUbicaciones": 720,
   *       "totalHorarios": 720,
   *       "primerEvento": "2026-03-01T08:00:00Z",
   *       "ultimoEvento": "2026-03-01T22:00:00Z",
   *       "duracionOperacion": "14:00:00",
   *       "etaPromedioMinutos": 4.2,
   *       "ultimaUbicacion": { "lat": -33.4512, "lng": -70.6641, "registradaEn": "..." },
   *       "paraderosVisitados": [
   *         { "paradero": "PAR-BAQUEDANO", "horaLlegada": "08:05:00",
   *           "etaMinutos": 3, "cantidadPasos": 90 },
   *         ...
   *       ]
   *     }
   *   ]
   * }
   */
  @GetMapping(value = "/reporte", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ReporteDTO> getReporte(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
  ) {
    log.info("[GET] Reporte solicitado para fecha={}", fecha);
    return ResponseEntity.ok(reporteService.generarReporte(fecha));
  }

  /**
   * POST /api/reporte/generar?fecha=2026-03-01
   *
   * Genera el reporte, lo devuelve como JSON Y ademas lo guarda como
   * archivo reporte_YYYY-MM-DD.json en /app/reportes/ dentro del contenedor.
   */
  @PostMapping(value = "/reporte/generar", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ReporteDTO> generarYGuardarReporte(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
  ) {
    log.info("[POST] Generando y guardando reporte para fecha={}", fecha);
    return ResponseEntity.ok(reporteService.generarYGuardarReporte(fecha));
  }
}
