package com.example.movilidadmdq.dto;

import com.example.movilidadmdq.enums.TipoTransporte;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Cuántas veces se eligió una opción de transporte (RF33).
 * <p>
 * Es una porción del gráfico de opciones elegidas del panel de estadísticas del admin.
 */
public record EleccionesPorOpcionResponse(
        /** La opción que tocó el usuario al cotizar (RF10). */
        @Schema(description = "Opción de transporte", example = "UBER")
        TipoTransporte tipo,

        /** Cuántos viajes terminaron con esa opción elegida. */
        @Schema(description = "Cantidad de veces que se eligió", example = "7")
        Long cantidad
) {
}
