package com.example.movilidadmdq.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lo que muestra la pantalla Mi ahorro (RF32): el total y el gráfico por mes.
 * <p>
 * El ahorro de un viaje es la diferencia entre la opción más cara de esa búsqueda y la que
 * eligió el usuario. Solo cuentan los viajes donde tocó una opción.
 */
public record AhorroResponse(
        /** Todo lo que ahorró desde que usa la app, en pesos. */
        @Schema(description = "Ahorro total en pesos", example = "12800.00")
        BigDecimal total,

        /** Cuántos viajes con una opción elegida entraron en la cuenta. Con 0 el front muestra el aviso. */
        @Schema(description = "Cantidad de viajes que suman al ahorro", example = "7")
        Long viajes,

        /** Los últimos meses, del más viejo al más nuevo, con 0 en los meses sin ahorro. */
        @Schema(description = "Ahorro de cada uno de los últimos meses")
        List<AhorroPorMesResponse> porMes
) {
}
