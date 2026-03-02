package cl.transporte.producer_ubicacion.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record UbicacionMsg(
    @NotBlank String vehiculoId,
    @NotNull double lat,
    @NotNull double lng,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp
) {}
