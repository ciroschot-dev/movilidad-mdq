package com.example.movilidadmdq.service;

import com.example.movilidadmdq.dto.AhorroPorMesResponse;
import com.example.movilidadmdq.dto.AhorroResponse;
import com.example.movilidadmdq.dto.BusquedasPorDiaResponse;
import com.example.movilidadmdq.dto.EleccionesPorOpcionResponse;
import com.example.movilidadmdq.dto.EstadisticasResponse;
import com.example.movilidadmdq.enums.TipoTransporte;
import com.example.movilidadmdq.exception.OperacionNoPermitidaException;
import com.example.movilidadmdq.model.Usuario;
import com.example.movilidadmdq.model.Viaje;
import com.example.movilidadmdq.repository.UsuarioRepository;
import com.example.movilidadmdq.repository.ViajeRepository;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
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

    @Test
    void testObtenerAhorroSumaLaDiferenciaConLaOpcionMasCara() {
        log.info("INICIO TEST: testObtenerAhorroSumaLaDiferenciaConLaOpcionMasCara - Valida el total y el gráfico por mes de Mi ahorro (RF32).");

        // GIVEN 3 viajes en los que eligió la más barata: dos este mes y uno hace dos meses
        Usuario usuario = crearUsuario(1L);
        LocalDateTime ahora = LocalDateTime.now();
        when(viajeRepository.findByUsuarioIdOrderByFechaHoraDesc(1L)).thenReturn(List.of(
                crearViaje(ahora, "5000", "4000", "3000", TipoTransporte.DIDI),     // ahorra 2000
                crearViaje(ahora, "2500", "3000", "2800", TipoTransporte.TAXI),     // ahorra 500
                crearViaje(ahora.minusMonths(2), "6000", "4500", null, TipoTransporte.UBER))); // ahorra 1500

        // WHEN abre Mi ahorro
        AhorroResponse ahorro = historialViajeService.obtenerAhorro(usuario, 1L);

        // THEN ve el total y los últimos 6 meses, terminando en el actual
        assertEquals(0, new BigDecimal("4000").compareTo(ahorro.total()));
        assertEquals(3L, ahorro.viajes());
        List<AhorroPorMesResponse> porMes = ahorro.porMes();
        assertEquals(HistorialViajeService.MESES_DE_AHORRO, porMes.size());
        assertEquals(YearMonth.now().toString(), porMes.get(5).mes());
        assertEquals(0, new BigDecimal("2500").compareTo(porMes.get(5).ahorro()));
        assertEquals(0, new BigDecimal("1500").compareTo(porMes.get(3).ahorro()));
        assertEquals(0, BigDecimal.ZERO.compareTo(porMes.get(4).ahorro()));

        log.info("FIN TEST: testObtenerAhorroSumaLaDiferenciaConLaOpcionMasCara - PASÓ EXITOSAMENTE");
    }

    @Test
    void testObtenerAhorroSinViajesElegidosDaCero() {
        log.info("INICIO TEST: testObtenerAhorroSinViajesElegidosDaCero - Valida que sin viajes con opción elegida no haya ahorro (RF32).");

        // GIVEN solo una búsqueda sin opción elegida y otra donde lo elegido no se pudo cotizar
        Usuario usuario = crearUsuario(1L);
        LocalDateTime ahora = LocalDateTime.now();
        when(viajeRepository.findByUsuarioIdOrderByFechaHoraDesc(1L)).thenReturn(List.of(
                crearViaje(ahora, "5000", "4000", "3000", null),
                crearViaje(ahora, "5000", null, "3000", TipoTransporte.UBER)));

        // WHEN abre Mi ahorro
        AhorroResponse ahorro = historialViajeService.obtenerAhorro(usuario, 1L);

        // THEN no cuenta ningún viaje, así el front muestra el aviso
        assertEquals(0L, ahorro.viajes());
        assertEquals(0, BigDecimal.ZERO.compareTo(ahorro.total()));
        assertEquals(HistorialViajeService.MESES_DE_AHORRO, ahorro.porMes().size());

        log.info("FIN TEST: testObtenerAhorroSinViajesElegidosDaCero - PASÓ EXITOSAMENTE");
    }

    @Test
    void testObtenerAhorroDeOtroUsuarioDa403() {
        log.info("INICIO TEST: testObtenerAhorroDeOtroUsuarioDa403 - Valida que nadie vea el ahorro de otra cuenta.");

        // GIVEN el usuario 1 pide el ahorro del usuario 2 → THEN se rechaza
        assertThrows(OperacionNoPermitidaException.class,
                () -> historialViajeService.obtenerAhorro(crearUsuario(1L), 2L));

        log.info("FIN TEST: testObtenerAhorroDeOtroUsuarioDa403 - PASÓ EXITOSAMENTE");
    }

    private Usuario crearUsuario(Long id) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    // Un viaje con los tres precios (null si esa app no se pudo cotizar) y la opción elegida
    private Viaje crearViaje(LocalDateTime fechaHora, String taxi, String uber, String didi, TipoTransporte elegido) {
        Viaje viaje = new Viaje();
        viaje.setFechaHora(fechaHora);
        viaje.setPrecioTaxi(taxi != null ? new BigDecimal(taxi) : null);
        viaje.setPrecioUber(uber != null ? new BigDecimal(uber) : null);
        viaje.setPrecioDidi(didi != null ? new BigDecimal(didi) : null);
        viaje.setTipoElegido(elegido);
        return viaje;
    }
}
