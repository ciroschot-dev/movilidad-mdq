package com.example.movilidadmdq.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Cuánto ahorró el usuario en un mes (RF32).
 * <p>
 * Es una barra del gráfico de la pantalla Mi ahorro.
 */
public record AhorroPorMesResponse(
        /** El mes, sin día: todos los viajes de ese mes suman juntos. */
        @Schema(description = "Mes del ahorro (aaaa-mm)", example = "2026-11")
        String mes,

        /** Lo que ahorró en los viajes de ese mes, en pesos. */
        @Schema(description = "Ahorro del mes en pesos", example = "3250.00")
        BigDecimal ahorro
) {
}
