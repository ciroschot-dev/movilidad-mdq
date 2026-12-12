package com.example.movilidadmdq.repository;

import com.example.movilidadmdq.dto.BusquedasPorDiaResponse;
import com.example.movilidadmdq.dto.DestinoPopularResponse;
import com.example.movilidadmdq.dto.EleccionesPorOpcionResponse;
import com.example.movilidadmdq.enums.Role;
import com.example.movilidadmdq.enums.TipoTransporte;
import com.example.movilidadmdq.model.Usuario;
import com.example.movilidadmdq.model.Viaje;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class ViajeRepositoryTest {

    @Autowired
    private ViajeRepository viajeRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void testFindByUsuarioIdOrderByFechaHoraDesc() {
        // GIVEN
        Usuario usuario = new Usuario();
        usuario.setUsername("tester");
        usuario.setPassword("pass");
        usuario.setEmail("test@test.com");
        usuario.setRole(Role.USER);
        usuario = usuarioRepository.save(usuario);

        Viaje viaje1 = new Viaje();
        viaje1.setOrigen("A");
        viaje1.setDestino("B");
        viaje1.setDistanciaEnMetros(1000L);
        viaje1.setTiempoEstimadoMin(10);
        viaje1.setPrecioTaxi(new BigDecimal("1000"));
        viaje1.setUsuario(usuario);
        viajeRepository.save(viaje1);

        Viaje viaje2 = new Viaje();
        viaje2.setOrigen("C");
        viaje2.setDestino("D");
        viaje2.setDistanciaEnMetros(2000L);
        viaje2.setTiempoEstimadoMin(20);
        viaje2.setPrecioTaxi(new BigDecimal("2000"));
        viaje2.setUsuario(usuario);
        viajeRepository.save(viaje2);

        // WHEN
        List<Viaje> resultados = viajeRepository.findByUsuarioIdOrderByFechaHoraDesc(usuario.getId());

        // THEN
        assertEquals(2, resultados.size());
        assertEquals("C", resultados.get(0).getOrigen()); // El último guardado debería ser el primero por fechaHora desc
    }

    @Test
    void testFindPopularDestinationsCuentaYOrdena() {
        // GIVEN un usuario con tres viajes, dos hacia el mismo destino
        Usuario usuario = new Usuario();
        usuario.setUsername("tester2");
        usuario.setPassword("pass");
        usuario.setEmail("test2@test.com");
        usuario.setRole(Role.USER);
        usuario = usuarioRepository.save(usuario);

        viajeRepository.save(crearViaje(usuario, "Plaza Mitre"));
        viajeRepository.save(crearViaje(usuario, "Plaza Mitre"));
        viajeRepository.save(crearViaje(usuario, "Playa Grande"));

        // WHEN se pide el ranking sin fechas (el service completa los valores por defecto)
        List<DestinoPopularResponse> ranking = viajeRepository.findPopularDestinations(
                LocalDateTime.of(1970, 1, 1, 0, 0),
                LocalDateTime.of(2999, 12, 31, 23, 59),
                PageRequest.of(0, 10));

        // THEN el que más se buscó va primero, con su cantidad
        assertEquals(2, ranking.size());
        assertEquals("Plaza Mitre", ranking.get(0).destino());
        assertEquals(2L, ranking.get(0).cantidad());
    }

    @Test
    void testContarBusquedasPorDiaAgrupaElDiaEntero() {
        // GIVEN dos búsquedas el mismo día a distinta hora y una al día siguiente
        Usuario usuario = crearUsuario("tester3");
        LocalDate ayer = LocalDate.now().minusDays(1);
        viajeRepository.save(crearViaje(usuario, "Plaza Mitre", ayer.atTime(9, 0), null));
        viajeRepository.save(crearViaje(usuario, "Plaza Mitre", ayer.atTime(21, 30), null));
        viajeRepository.save(crearViaje(usuario, "Playa Grande", ayer.plusDays(1).atTime(10, 0), null));

        // WHEN se cuentan desde ayer
        List<BusquedasPorDiaResponse> porDia = viajeRepository.contarBusquedasPorDia(ayer.atStartOfDay());

        // THEN las dos de ayer cuentan juntas, aunque sean a distinta hora
        assertEquals(2, porDia.size());
        assertEquals(ayer, porDia.get(0).dia());
        assertEquals(2L, porDia.get(0).cantidad());
        assertEquals(1L, porDia.get(1).cantidad());
    }

    @Test
    void testContarEleccionesPorOpcionIgnoraLasQueSoloConsultaron() {
        // GIVEN dos viajes con Uber elegido, uno con taxi y uno que quedó en "solo consulta"
        Usuario usuario = crearUsuario("tester4");
        LocalDateTime hoy = LocalDate.now().atTime(12, 0);
        viajeRepository.save(crearViaje(usuario, "A", hoy, TipoTransporte.UBER));
        viajeRepository.save(crearViaje(usuario, "B", hoy, TipoTransporte.UBER));
        viajeRepository.save(crearViaje(usuario, "C", hoy, TipoTransporte.TAXI));
        viajeRepository.save(crearViaje(usuario, "D", hoy, null));

        // WHEN se cuentan las elecciones de hoy
        Map<TipoTransporte, Long> porOpcion = viajeRepository.contarEleccionesPorOpcion(LocalDate.now().atStartOfDay())
                .stream()
                .collect(Collectors.toMap(EleccionesPorOpcionResponse::tipo, EleccionesPorOpcionResponse::cantidad));

        // THEN cuenta cada opción elegida y deja afuera el viaje sin elección
        assertEquals(2, porOpcion.size());
        assertEquals(2L, porOpcion.get(TipoTransporte.UBER));
        assertEquals(1L, porOpcion.get(TipoTransporte.TAXI));
    }

    // Usuario dueño de los viajes de las estadísticas: cada test usa uno propio, el username no se repite
    private Usuario crearUsuario(String username) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword("pass");
        usuario.setEmail(username + "@test.com");
        usuario.setRole(Role.USER);
        return usuarioRepository.save(usuario);
    }

    // Viaje con fecha y opción elegida, que es lo que miran las consultas de estadísticas
    private Viaje crearViaje(Usuario usuario, String destino, LocalDateTime fechaHora, TipoTransporte elegido) {
        Viaje viaje = crearViaje(usuario, destino);
        viaje.setFechaHora(fechaHora);
        viaje.setTipoElegido(elegido);
        return viaje;
    }

    // Arma un viaje mínimo, que es todo lo que la consulta del ranking necesita
    private Viaje crearViaje(Usuario usuario, String destino) {
        Viaje viaje = new Viaje();
        viaje.setOrigen("Origen");
        viaje.setDestino(destino);
        viaje.setDistanciaEnMetros(1000L);
        viaje.setTiempoEstimadoMin(10);
        viaje.setPrecioTaxi(new BigDecimal("1000"));
        viaje.setUsuario(usuario);
        return viaje;
    }
}
