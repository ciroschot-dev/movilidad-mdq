package com.example.movilidadmdq.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * Cuántas búsquedas de viaje se hicieron en un día (RF33).
 * <p>
 * Es un punto del gráfico de búsquedas por día del panel de estadísticas del admin.
 */
public record BusquedasPorDiaResponse(
        /** El día, sin hora: todas las búsquedas de ese día cuentan juntas. */
        @Schema(description = "Día de las búsquedas", example = "2026-11-28")
        LocalDate dia,

        /** Cuántos viajes se calcularon ese día, de todos los usuarios. */
        @Schema(description = "Cantidad de búsquedas de ese día", example = "12")
        Long cantidad
) {
}
