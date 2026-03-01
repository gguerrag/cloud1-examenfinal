package cl.duoc.monitororacle.service;

import cl.duoc.monitororacle.entity.HorarioEvento;
import cl.duoc.monitororacle.entity.ResumenDia;
import cl.duoc.monitororacle.entity.UbicacionEvento;
import cl.duoc.monitororacle.repo.HorarioRepo;
import cl.duoc.monitororacle.repo.ResumenRepo;
import cl.duoc.monitororacle.repo.UbicacionRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ResumenService {

  private static final Logger log = LoggerFactory.getLogger(ResumenService.class);

  private final UbicacionRepo ubicacionRepo;
  private final HorarioRepo horarioRepo;
  private final ResumenRepo resumenRepo;
  private final ReporteService reporteService;
  private final ZoneId zone;

  public ResumenService(
      UbicacionRepo ubicacionRepo,
      HorarioRepo horarioRepo,
      ResumenRepo resumenRepo,
      ReporteService reporteService,
      @Value("${appzone.tz:America/Santiago}") String tz
  ) {
    this.ubicacionRepo = ubicacionRepo;
    this.horarioRepo = horarioRepo;
    this.resumenRepo = resumenRepo;
    this.reporteService = reporteService;
    this.zone = ZoneId.of(tz);
  }

  /**
   * Ejecuta automaticamente al final del dia (23:59):
   * 1. Genera y persiste el resumen en Oracle
   * 2. Genera el reporte JSON y lo guarda en disco
   */
  @Scheduled(cron = "0 59 23 * * *", zone = "America/Santiago")
  public void resumenFinDia() {
    LocalDate hoy = LocalDate.now(zone);
    log.info("[RESUMEN] Iniciando generacion automatica del dia {}", hoy);
    List<ResumenDia> resultados = generarResumen(hoy);
    log.info("[RESUMEN] Resumen persistido para {} vehiculos", resultados.size());
    // Generar y guardar el reporte JSON en disco
    reporteService.generarYGuardarReporte(hoy);
  }

  /**
   * Genera el resumen del dia para todos los vehiculos con actividad.
   * Puede invocarse manualmente via POST /api/resumen/generar
   */
  public List<ResumenDia> generarResumen(LocalDate fecha) {
    Instant start = fecha.atStartOfDay(zone).toInstant();
    Instant end = fecha.plusDays(1).atStartOfDay(zone).toInstant();

    // Obtener vehiculos con actividad en el dia (dinamico, no hardcodeado)
    List<String> vehiculos = ubicacionRepo.findDistinctVehiculoIds();
    if (vehiculos.isEmpty()) {
      log.warn("[RESUMEN] No hay vehiculos con ubicaciones registradas para {}", fecha);
      return List.of();
    }

    List<ResumenDia> resultados = new ArrayList<>();

    for (String vehiculoId : vehiculos) {
      List<UbicacionEvento> ubicaciones = ubicacionRepo
          .findByVehiculoIdAndTsEventoBetween(vehiculoId, start, end);
      List<HorarioEvento> horarios = horarioRepo
          .findByVehiculoIdAndTsEventoBetween(vehiculoId, start, end);

      if (ubicaciones.isEmpty() && horarios.isEmpty()) continue;

      // Calcular primer y ultimo evento del dia
      Instant primer = Stream.of(
          ubicaciones.stream().map(UbicacionEvento::getTsEvento).min(Comparator.naturalOrder()).orElse(null),
          horarios.stream().map(HorarioEvento::getTsEvento).min(Comparator.naturalOrder()).orElse(null)
      ).filter(Objects::nonNull).min(Comparator.naturalOrder()).orElse(null);

      Instant ultimo = Stream.of(
          ubicaciones.stream().map(UbicacionEvento::getTsEvento).max(Comparator.naturalOrder()).orElse(null),
          horarios.stream().map(HorarioEvento::getTsEvento).max(Comparator.naturalOrder()).orElse(null)
      ).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);

      // Paraderos visitados (distintos, ordenados)
      String paraderosVisitados = horarios.stream()
          .map(HorarioEvento::getParadero)
          .filter(Objects::nonNull)
          .distinct()
          .sorted()
          .collect(Collectors.joining(", "));

      ResumenDia resumen = new ResumenDia(
          fecha,
          vehiculoId,
          ubicaciones.size(),
          horarios.size(),
          primer,
          ultimo,
          paraderosVisitados
      );

      resultados.add(resumenRepo.save(resumen));
      log.info("[RESUMEN] {} -> ubicaciones={} horarios={} paraderos={}",
          vehiculoId, ubicaciones.size(), horarios.size(), paraderosVisitados);
    }

    return resultados;
  }
}
