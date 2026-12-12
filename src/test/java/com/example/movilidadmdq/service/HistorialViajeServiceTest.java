package com.example.movilidadmdq.service;

import com.example.movilidadmdq.dto.BusquedasPorDiaResponse;
import com.example.movilidadmdq.dto.EleccionesPorOpcionResponse;
import com.example.movilidadmdq.dto.EstadisticasResponse;
import com.example.movilidadmdq.enums.TipoTransporte;
import com.example.movilidadmdq.repository.UsuarioRepository;
import com.example.movilidadmdq.repository.ViajeRepository;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
@Slf4j
class HistorialViajeServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ViajeRepository viajeRepository;

    @InjectMocks
    private HistorialViajeService historialViajeService;

    @Test
    void testObtenerEstadisticasCompletaLosDiasYOpcionesVacios() {
        log.info("INICIO TEST: testObtenerEstadisticasCompletaLosDiasYOpcionesVacios - Valida que los gráficos del admin (RF33) muestren el mes entero y las tres opciones, aunque no haya datos.");

        // GIVEN la base solo tiene búsquedas hoy y solo eligieron Uber
        LocalDate hoy = LocalDate.now();
        when(viajeRepository.contarBusquedasPorDia(any()))
                .thenReturn(List.of(new BusquedasPorDiaResponse(hoy, 4L)));
        when(viajeRepository.contarEleccionesPorOpcion(any()))
                .thenReturn(List.of(new EleccionesPorOpcionResponse(TipoTransporte.UBER, 3L)));

        // WHEN se piden las estadísticas
        EstadisticasResponse estadisticas = historialViajeService.obtenerEstadisticas();

        // THEN vienen los 30 días en orden, terminando hoy, y los que no tuvieron búsquedas con 0
        List<BusquedasPorDiaResponse> porDia = estadisticas.busquedasPorDia();
        assertEquals(HistorialViajeService.DIAS_DE_ESTADISTICAS, porDia.size());
        assertEquals(hoy.minusDays(29), porDia.get(0).dia());
        assertEquals(0L, porDia.get(0).cantidad());
        assertEquals(hoy, porDia.get(29).dia());
        assertEquals(4L, porDia.get(29).cantidad());

        // Y siempre las tres opciones, en orden Taxi, Uber, Didi
        List<EleccionesPorOpcionResponse> porOpcion = estadisticas.eleccionesPorOpcion();
        assertEquals(List.of(
                new EleccionesPorOpcionResponse(TipoTransporte.TAXI, 0L),
                new EleccionesPorOpcionResponse(TipoTransporte.UBER, 3L),
                new EleccionesPorOpcionResponse(TipoTransporte.DIDI, 0L)), porOpcion);

        log.info("FIN TEST: testObtenerEstadisticasCompletaLosDiasYOpcionesVacios - PASÓ EXITOSAMENTE");
    }
}
