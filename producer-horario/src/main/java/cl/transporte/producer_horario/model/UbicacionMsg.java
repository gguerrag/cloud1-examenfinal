package cl.transporte.producer_horario.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record UbicacionMsg(
    String vehiculoId,
    double lat,
    double lng,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp
) {}
