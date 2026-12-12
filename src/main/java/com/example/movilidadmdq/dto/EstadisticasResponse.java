package com.example.movilidadmdq.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Los datos de los gráficos del panel de estadísticas del admin (RF33), en un solo pedido.
 * <p>
 * Los dos cubren los mismos días, así se pueden leer juntos.
 */
public record EstadisticasResponse(
        /** Un punto por día, del más viejo al de hoy; los días sin búsquedas vienen con 0. */
        @Schema(description = "Búsquedas por día, del más viejo al más nuevo")
        List<BusquedasPorDiaResponse> busquedasPorDia,

        /** Siempre las tres opciones (Taxi, Uber y Didi), aunque alguna tenga 0. */
        @Schema(description = "Cantidad de veces que se eligió cada opción")
        List<EleccionesPorOpcionResponse> eleccionesPorOpcion
) {
}
