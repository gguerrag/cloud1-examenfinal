package cl.transporte.producer_horario.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record HorarioMsg(
    String vehiculoId,
    String paradero,
    int etaMinutos,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp
) {}
