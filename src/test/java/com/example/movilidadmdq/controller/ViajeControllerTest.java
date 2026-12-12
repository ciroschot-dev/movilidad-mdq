package com.example.movilidadmdq.controller;

import com.example.movilidadmdq.dto.CalculoViajeRequest;
import com.example.movilidadmdq.dto.EstadisticasResponse;
import com.example.movilidadmdq.enums.Role;
import com.example.movilidadmdq.enums.TipoTransporte;
import com.example.movilidadmdq.model.Usuario;
import com.example.movilidadmdq.service.HistorialViajeService;
import com.example.movilidadmdq.service.ViajeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.config.import="
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Slf4j
class ViajeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ViajeService viajeService;

    @MockitoBean
    private com.example.movilidadmdq.repository.UsuarioRepository usuarioRepository;

    @MockitoBean
    private HistorialViajeService historialViajeService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testCalcularViajeSinAuthDeberiaDar401() throws Exception {
        log.info("INICIO TEST: testCalcularViajeSinAuthDeberiaDar401 - Valida que el acceso a /viajes/calcular sin token sea denegado (401).");

        CalculoViajeRequest request = new CalculoViajeRequest(
                "Origen", "Destino",
                null, null, null, null, null,
                null, null, null, null, null
        );

        mockMvc.perform(post("/viajes/calcular")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
                
        log.info("FIN TEST: testCalcularViajeSinAuthDeberiaDar401 - PASÓ EXITOSAMENTE");
    }

    @Test
    void testCalcularViajeConAuthDeberiaDar200() throws Exception {
        log.info("INICIO TEST: testCalcularViajeConAuthDeberiaDar200 - Valida que el acceso a /viajes/calcular con token válido sea permitido (200).");

        CalculoViajeRequest request = new CalculoViajeRequest(
                "Origen", "Destino",
                null, null, null, null, null,
                null, null, null, null, null
        );

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setUsername("testuser");
        usuario.setRole(Role.USER);

        when(viajeService.calcularViaje(any(), eq(1L))).thenReturn(new ArrayList<>());
        when(usuarioRepository.findByUsername("testuser")).thenReturn(Optional.of(usuario));

        mockMvc.perform(post("/viajes/calcular")
                .with(user(usuario)) // Simula el principal como objeto Usuario
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
                
        log.info("FIN TEST: testCalcularViajeConAuthDeberiaDar200 - PASÓ EXITOSAMENTE");
    }

    @Test
    void testRegistrarEleccionDeberiaGuardarElTipoElegido() throws Exception {
        log.info("INICIO TEST: testRegistrarEleccionDeberiaGuardarElTipoElegido - Valida que al tocar una opción (RF10) el back guarde el medio elegido.");

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setUsername("testuser");
        usuario.setRole(Role.USER);

        when(usuarioRepository.findByUsername("testuser")).thenReturn(Optional.of(usuario));

        mockMvc.perform(put("/viajes/7/opcion-elegida")
                .with(user(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipo\":\"UBER\"}"))
                .andExpect(status().isOk());

        verify(historialViajeService).registrarEleccion(7L, TipoTransporte.UBER, 1L);

        log.info("FIN TEST: testRegistrarEleccionDeberiaGuardarElTipoElegido - PASÓ EXITOSAMENTE");
    }

    @Test
    void testRegistrarEleccionSinTipoDeberiaDar400() throws Exception {
        log.info("INICIO TEST: testRegistrarEleccionSinTipoDeberiaDar400 - Valida que sin el medio elegido el back rechace el pedido.");

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setUsername("testuser");
        usuario.setRole(Role.USER);

        when(usuarioRepository.findByUsername("testuser")).thenReturn(Optional.of(usuario));

        mockMvc.perform(put("/viajes/7/opcion-elegida")
                .with(user(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());

        log.info("FIN TEST: testRegistrarEleccionSinTipoDeberiaDar400 - PASÓ EXITOSAMENTE");
    }

    @Test
    void testEstadisticasConUserDeberiaDar403() throws Exception {
        log.info("INICIO TEST: testEstadisticasConUserDeberiaDar403 - Valida que un USER no pueda ver las estadísticas de uso (RF33).");

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setUsername("testuser");
        usuario.setRole(Role.USER);

        mockMvc.perform(get("/viajes/admin/estadisticas").with(user(usuario)))
                .andExpect(status().isForbidden());

        log.info("FIN TEST: testEstadisticasConUserDeberiaDar403 - PASÓ EXITOSAMENTE");
    }

    @Test
    void testEstadisticasConAdminDeberiaDar200() throws Exception {
        log.info("INICIO TEST: testEstadisticasConAdminDeberiaDar200 - Valida que el admin reciba los datos de los gráficos (RF33).");

        Usuario admin = new Usuario();
        admin.setId(2L);
        admin.setUsername("admin");
        admin.setRole(Role.ADMIN);

        when(historialViajeService.obtenerEstadisticas())
                .thenReturn(new EstadisticasResponse(new ArrayList<>(), new ArrayList<>()));

        mockMvc.perform(get("/viajes/admin/estadisticas").with(user(admin)))
                .andExpect(status().isOk());

        log.info("FIN TEST: testEstadisticasConAdminDeberiaDar200 - PASÓ EXITOSAMENTE");
    }
}
