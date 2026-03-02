package cl.duoc.monitororacle.service;

import cl.duoc.monitororacle.dto.ReporteDTO;
import cl.duoc.monitororacle.entity.HorarioEvento;
import cl.duoc.monitororacle.entity.UbicacionEvento;
import cl.duoc.monitororacle.repo.HorarioRepo;
import cl.duoc.monitororacle.repo.UbicacionRepo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private static final Logger log = LoggerFactory.getLogger(ReporteService.class);

    private final UbicacionRepo ubicacionRepo;
    private final HorarioRepo horarioRepo;
    private final ZoneId zone;
    private final String reporteDir;
    private final ObjectMapper objectMapper;

    public ReporteService(
            UbicacionRepo ubicacionRepo,
            HorarioRepo horarioRepo,
            @Value("${appzone.tz:America/Santiago}") String tz,
            @Value("${app.reporte.directorio:/app/reportes}") String reporteDir
    ) {
        this.ubicacionRepo = ubicacionRepo;
        this.horarioRepo = horarioRepo;
        this.zone = ZoneId.of(tz);
        this.reporteDir = reporteDir;

        // Configurar ObjectMapper con pretty-print y soporte para tipos Java 8
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * Genera el ReporteDTO para una fecha dada con toda la informacion
     * del dia: totales, detalle por vehiculo, paraderos con horario de llegada,
     * ultima ubicacion GPS y duracion de operacion.
     */
    public ReporteDTO generarReporte(LocalDate fecha) {
        Instant start = fecha.atStartOfDay(zone).toInstant();
        Instant end   = fecha.plusDays(1).atStartOfDay(zone).toInstant();

        List<String> vehiculos = ubicacionRepo.findDistinctVehiculoIds();

        List<ReporteDTO.VehiculoReporteDTO> detalleVehiculos = new ArrayList<>();
        long totalUbicacionesGlobal = 0;
        long totalHorariosGlobal    = 0;
        Set<String> paraderosGlobales = new TreeSet<>();

        for (String vehiculoId : vehiculos) {
            List<UbicacionEvento> ubicaciones = ubicacionRepo
                    .findByVehiculoIdAndTsEventoBetween(vehiculoId, start, end);
            List<HorarioEvento> horarios = horarioRepo
                    .findByVehiculoIdAndTsEventoBetween(vehiculoId, start, end);

            if (ubicaciones.isEmpty() && horarios.isEmpty()) continue;

            totalUbicacionesGlobal += ubicaciones.size();
            totalHorariosGlobal    += horarios.size();

            // ── Primer y ultimo evento ─────────────────────────────────────
            Instant primerEvento = ubicaciones.stream()
                    .map(UbicacionEvento::getTsEvento)
                    .min(Comparator.naturalOrder())
                    .orElse(null);

            Instant ultimoEvento = ubicaciones.stream()
                    .map(UbicacionEvento::getTsEvento)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            // ── Duracion de operacion ──────────────────────────────────────
            String duracion = calcularDuracion(primerEvento, ultimoEvento);

            // ── Paraderos visitados con primera hora de llegada y pasos ───
            Map<String, List<HorarioEvento>> agrupadosPorParadero = horarios.stream()
                    .collect(Collectors.groupingBy(HorarioEvento::getParadero));

            List<ReporteDTO.ParaderoVisitadoDTO> paraderosVisitados = agrupadosPorParadero
                    .entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> {
                        String paradero = entry.getKey();
                        List<HorarioEvento> eventos = entry.getValue();
                        paraderosGlobales.add(paradero);

                        // Primera llegada al paradero
                        Instant primeraLlegada = eventos.stream()
                                .map(HorarioEvento::getTsEvento)
                                .min(Comparator.naturalOrder())
                                .orElse(null);

                        // ETA del primer evento en ese paradero
                        int etaMinutos = eventos.stream()
                                .findFirst()
                                .map(HorarioEvento::getEtaMin)
                                .orElse(0);

                        return new ReporteDTO.ParaderoVisitadoDTO(
                                paradero,
                                primeraLlegada,
                                etaMinutos,
                                eventos.size()
                        );
                    })
                    .collect(Collectors.toList());

            // ── ETA promedio ───────────────────────────────────────────────
            double etaPromedio = horarios.stream()
                    .mapToInt(HorarioEvento::getEtaMin)
                    .average()
                    .orElse(0.0);

            // ── Ultima ubicacion GPS ───────────────────────────────────────
            ReporteDTO.UbicacionDTO ultimaUbicacion = ubicaciones.stream()
                    .max(Comparator.comparing(UbicacionEvento::getTsEvento))
                    .map(u -> new ReporteDTO.UbicacionDTO(u.getLat(), u.getLng(), u.getTsEvento()))
                    .orElse(null);

            // ── Armar DTO del vehiculo ─────────────────────────────────────
            ReporteDTO.VehiculoReporteDTO dto = new ReporteDTO.VehiculoReporteDTO();
            dto.setVehiculoId(vehiculoId);
            dto.setTotalUbicaciones(ubicaciones.size());
            dto.setTotalHorarios(horarios.size());
            dto.setPrimerEvento(primerEvento);
            dto.setUltimoEvento(ultimoEvento);
            dto.setDuracionOperacion(duracion);
            dto.setParaderosVisitados(paraderosVisitados);
            dto.setEtaPromedioMinutos(Math.round(etaPromedio * 10.0) / 10.0);
            dto.setUltimaUbicacion(ultimaUbicacion);

            detalleVehiculos.add(dto);
        }

        // ── Resumen general ────────────────────────────────────────────────
        ReporteDTO.ResumenGeneralDTO resumenGeneral = new ReporteDTO.ResumenGeneralDTO(
                detalleVehiculos.size(),
                totalUbicacionesGlobal,
                totalHorariosGlobal,
                new ArrayList<>(paraderosGlobales)
        );

        ReporteDTO reporte = new ReporteDTO(
                Instant.now(),
                fecha,
                resumenGeneral,
                detalleVehiculos
        );

        log.info("[REPORTE] Generado para fecha={} -> {} vehiculos, {} ubicaciones, {} horarios",
                fecha, detalleVehiculos.size(), totalUbicacionesGlobal, totalHorariosGlobal);

        return reporte;
    }

    /**
     * Genera el reporte y ademas lo guarda como archivo JSON en disco.
     * Util para el resumen de fin de dia.
     */
    public ReporteDTO generarYGuardarReporte(LocalDate fecha) {
        ReporteDTO reporte = generarReporte(fecha);
        guardarReporteEnDisco(reporte, fecha);
        return reporte;
    }

    /**
     * Serializa el ReporteDTO a JSON con pretty-print y lo escribe en disco.
     */
    private void guardarReporteEnDisco(ReporteDTO reporte, LocalDate fecha) {
        try {
            File directorio = new File(reporteDir);
            if (!directorio.exists()) {
                directorio.mkdirs();
            }

            String nombreArchivo = String.format("reporte_%s.json",
                    fecha.format(DateTimeFormatter.ISO_LOCAL_DATE));
            File archivo = new File(directorio, nombreArchivo);

            objectMapper.writeValue(archivo, reporte);
            log.info("[REPORTE] Guardado en: {}", archivo.getAbsolutePath());

        } catch (IOException e) {
            log.error("[REPORTE] Error guardando reporte en disco: {}", e.getMessage());
        }
    }

    /**
     * Serializa un ReporteDTO a String JSON formateado (pretty-print).
     * Usado para devolver directamente como respuesta HTTP.
     */
    public String serializarReporte(ReporteDTO reporte) {
        try {
            return objectMapper.writeValueAsString(reporte);
        } catch (IOException e) {
            log.error("[REPORTE] Error serializando reporte: {}", e.getMessage());
            return "{}";
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String calcularDuracion(Instant inicio, Instant fin) {
        if (inicio == null || fin == null) return "N/A";
        Duration duracion = Duration.between(inicio, fin);
        long horas   = duracion.toHours();
        long minutos = duracion.toMinutesPart();
        long segundos = duracion.toSecondsPart();
        return String.format("%02d:%02d:%02d", horas, minutos, segundos);
    }
}
