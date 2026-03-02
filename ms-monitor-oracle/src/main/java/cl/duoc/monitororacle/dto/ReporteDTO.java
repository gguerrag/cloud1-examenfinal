package cl.duoc.monitororacle.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Reporte diario de monitoreo del transporte publico.
 * Serializado con Jackson a un JSON bien estructurado.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"reporte", "generadoEn", "fecha", "resumenGeneral", "vehiculos"})
public class ReporteDTO {

    @JsonProperty("reporte")
    private final String reporte = "Reporte de Monitoreo de Transporte Publico";

    @JsonProperty("generadoEn")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private Instant generadoEn;

    @JsonProperty("fecha")
    private LocalDate fecha;

    @JsonProperty("resumenGeneral")
    private ResumenGeneralDTO resumenGeneral;

    @JsonProperty("vehiculos")
    private List<VehiculoReporteDTO> vehiculos;

    public ReporteDTO() {}

    public ReporteDTO(Instant generadoEn, LocalDate fecha,
                      ResumenGeneralDTO resumenGeneral,
                      List<VehiculoReporteDTO> vehiculos) {
        this.generadoEn = generadoEn;
        this.fecha = fecha;
        this.resumenGeneral = resumenGeneral;
        this.vehiculos = vehiculos;
    }

    public String getReporte() { return reporte; }
    public Instant getGeneradoEn() { return generadoEn; }
    public LocalDate getFecha() { return fecha; }
    public ResumenGeneralDTO getResumenGeneral() { return resumenGeneral; }
    public List<VehiculoReporteDTO> getVehiculos() { return vehiculos; }

    // ─── Clases internas ────────────────────────────────────────────────────

    /**
     * Totales globales del dia (todos los vehiculos sumados)
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonPropertyOrder({"totalVehiculos", "totalUbicacionesRegistradas",
                        "totalHorariosCalculados", "paraderosUnicos"})
    public static class ResumenGeneralDTO {

        @JsonProperty("totalVehiculos")
        private int totalVehiculos;

        @JsonProperty("totalUbicacionesRegistradas")
        private long totalUbicacionesRegistradas;

        @JsonProperty("totalHorariosCalculados")
        private long totalHorariosCalculados;

        @JsonProperty("paraderosUnicos")
        private List<String> paraderosUnicos;

        public ResumenGeneralDTO() {}

        public ResumenGeneralDTO(int totalVehiculos, long totalUbicacionesRegistradas,
                                  long totalHorariosCalculados, List<String> paraderosUnicos) {
            this.totalVehiculos = totalVehiculos;
            this.totalUbicacionesRegistradas = totalUbicacionesRegistradas;
            this.totalHorariosCalculados = totalHorariosCalculados;
            this.paraderosUnicos = paraderosUnicos;
        }

        public int getTotalVehiculos() { return totalVehiculos; }
        public long getTotalUbicacionesRegistradas() { return totalUbicacionesRegistradas; }
        public long getTotalHorariosCalculados() { return totalHorariosCalculados; }
        public List<String> getParaderosUnicos() { return paraderosUnicos; }
    }

    /**
     * Detalle por vehiculo
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonPropertyOrder({"vehiculoId", "totalUbicaciones", "totalHorarios",
                        "primerEvento", "ultimoEvento", "duracionOperacion",
                        "paraderosVisitados", "etaPromedioMinutos", "ultimaUbicacion"})
    public static class VehiculoReporteDTO {

        @JsonProperty("vehiculoId")
        private String vehiculoId;

        @JsonProperty("totalUbicaciones")
        private long totalUbicaciones;

        @JsonProperty("totalHorarios")
        private long totalHorarios;

        @JsonProperty("primerEvento")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
        private Instant primerEvento;

        @JsonProperty("ultimoEvento")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
        private Instant ultimoEvento;

        @JsonProperty("duracionOperacion")
        private String duracionOperacion;

        @JsonProperty("paraderosVisitados")
        private List<ParaderoVisitadoDTO> paraderosVisitados;

        @JsonProperty("etaPromedioMinutos")
        private double etaPromedioMinutos;

        @JsonProperty("ultimaUbicacion")
        private UbicacionDTO ultimaUbicacion;

        public VehiculoReporteDTO() {}

        public String getVehiculoId() { return vehiculoId; }
        public long getTotalUbicaciones() { return totalUbicaciones; }
        public long getTotalHorarios() { return totalHorarios; }
        public Instant getPrimerEvento() { return primerEvento; }
        public Instant getUltimoEvento() { return ultimoEvento; }
        public String getDuracionOperacion() { return duracionOperacion; }
        public List<ParaderoVisitadoDTO> getParaderosVisitados() { return paraderosVisitados; }
        public double getEtaPromedioMinutos() { return etaPromedioMinutos; }
        public UbicacionDTO getUltimaUbicacion() { return ultimaUbicacion; }

        public void setVehiculoId(String vehiculoId) { this.vehiculoId = vehiculoId; }
        public void setTotalUbicaciones(long totalUbicaciones) { this.totalUbicaciones = totalUbicaciones; }
        public void setTotalHorarios(long totalHorarios) { this.totalHorarios = totalHorarios; }
        public void setPrimerEvento(Instant primerEvento) { this.primerEvento = primerEvento; }
        public void setUltimoEvento(Instant ultimoEvento) { this.ultimoEvento = ultimoEvento; }
        public void setDuracionOperacion(String duracionOperacion) { this.duracionOperacion = duracionOperacion; }
        public void setParaderosVisitados(List<ParaderoVisitadoDTO> paraderosVisitados) { this.paraderosVisitados = paraderosVisitados; }
        public void setEtaPromedioMinutos(double etaPromedioMinutos) { this.etaPromedioMinutos = etaPromedioMinutos; }
        public void setUltimaUbicacion(UbicacionDTO ultimaUbicacion) { this.ultimaUbicacion = ultimaUbicacion; }
    }

    /**
     * Paradero con horario de llegada
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonPropertyOrder({"paradero", "horaLlegada", "etaMinutos", "cantidadPasos"})
    public static class ParaderoVisitadoDTO {

        @JsonProperty("paradero")
        private String paradero;

        @JsonProperty("horaLlegada")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss", timezone = "America/Santiago")
        private Instant horaLlegada;

        @JsonProperty("etaMinutos")
        private int etaMinutos;

        @JsonProperty("cantidadPasos")
        private long cantidadPasos;

        public ParaderoVisitadoDTO() {}

        public ParaderoVisitadoDTO(String paradero, Instant horaLlegada,
                                    int etaMinutos, long cantidadPasos) {
            this.paradero = paradero;
            this.horaLlegada = horaLlegada;
            this.etaMinutos = etaMinutos;
            this.cantidadPasos = cantidadPasos;
        }

        public String getParadero() { return paradero; }
        public Instant getHoraLlegada() { return horaLlegada; }
        public int getEtaMinutos() { return etaMinutos; }
        public long getCantidadPasos() { return cantidadPasos; }
    }

    /**
     * Ultima ubicacion GPS registrada del vehiculo
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonPropertyOrder({"lat", "lng", "registradaEn"})
    public static class UbicacionDTO {

        @JsonProperty("lat")
        private double lat;

        @JsonProperty("lng")
        private double lng;

        @JsonProperty("registradaEn")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
        private Instant registradaEn;

        public UbicacionDTO() {}

        public UbicacionDTO(double lat, double lng, Instant registradaEn) {
            this.lat = lat;
            this.lng = lng;
            this.registradaEn = registradaEn;
        }

        public double getLat() { return lat; }
        public double getLng() { return lng; }
        public Instant getRegistradaEn() { return registradaEn; }
    }
}
