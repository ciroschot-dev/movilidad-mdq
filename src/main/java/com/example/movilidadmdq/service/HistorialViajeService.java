package com.example.movilidadmdq.service;

import com.example.movilidadmdq.dto.AhorroPorMesResponse;
import com.example.movilidadmdq.dto.AhorroResponse;
import com.example.movilidadmdq.dto.BusquedasPorDiaResponse;
import com.example.movilidadmdq.dto.CalculoViajeRequest;
import com.example.movilidadmdq.dto.DestinoPopularResponse;
import com.example.movilidadmdq.dto.EleccionesPorOpcionResponse;
import com.example.movilidadmdq.dto.EstadisticasResponse;
import com.example.movilidadmdq.dto.ViajeFrecuenteResponse;
import com.example.movilidadmdq.dto.ViajeHistorialResponse;
import com.example.movilidadmdq.enums.TipoTransporte;
import com.example.movilidadmdq.exception.OperacionNoPermitidaException;
import com.example.movilidadmdq.exception.RecursoNoEncontradoException;
import com.example.movilidadmdq.model.Usuario;
import com.example.movilidadmdq.model.Viaje;
import com.example.movilidadmdq.repository.UsuarioRepository;
import com.example.movilidadmdq.repository.ViajeRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Persiste y consulta el registro de viajes: guarda cada viaje calculado en el
 * historial del usuario, consulta los destinos más buscados (panel admin) y
 * mapea la entidad {@link Viaje} al DTO que se devuelve al front.
 */
@Service
@RequiredArgsConstructor
public class HistorialViajeService
{
    private final UsuarioRepository usuarioRepository;
    private final ViajeRepository viajeRepository;

    /** Devuelve los 10 destinos más buscados, con filtros opcionales por fecha. */
    public List<DestinoPopularResponse> obtenerDestinosPopulares(LocalDateTime desde, LocalDateTime hasta)
    {
        // La fecha que no viene se completa acá con un rango abierto (desde 1970 hasta 2999), porque la
        // consulta no puede recibir NULL: PostgreSQL no sabe qué tipo comparar y devuelve un 500 en vez
        // de no filtrar
        return viajeRepository.findPopularDestinations(
                desde != null ? desde : LocalDateTime.of(1970, 1, 1, 0, 0),
                hasta != null ? hasta : LocalDateTime.of(2999, 12, 31, 23, 59),
                PageRequest.of(0, 10));
    }

    /** Cuántos días muestran los gráficos de estadísticas: el último mes, contando hoy. */
    public static final int DIAS_DE_ESTADISTICAS = 30;

    /**
     * Arma los datos de los gráficos del panel de estadísticas (RF33): búsquedas por día y
     * cuántas veces se eligió cada opción, los dos de los últimos {@value #DIAS_DE_ESTADISTICAS} días.
     */
    public EstadisticasResponse obtenerEstadisticas()
    {
        LocalDate hoy = LocalDate.now();
        LocalDate primerDia = hoy.minusDays(DIAS_DE_ESTADISTICAS - 1);
        LocalDateTime desde = primerDia.atStartOfDay();

        // La base solo devuelve los días con búsquedas; acá se completan los demás con 0,
        // así el gráfico muestra el mes entero sin saltearse días
        Map<LocalDate, Long> porDia = viajeRepository.contarBusquedasPorDia(desde).stream()
                .collect(Collectors.toMap(BusquedasPorDiaResponse::dia, BusquedasPorDiaResponse::cantidad));
        List<BusquedasPorDiaResponse> busquedasPorDia = primerDia.datesUntil(hoy.plusDays(1))
                .map(dia -> new BusquedasPorDiaResponse(dia, porDia.getOrDefault(dia, 0L)))
                .toList();

        // Lo mismo con las opciones: siempre van las tres, en el orden del enum (Taxi, Uber, Didi)
        Map<TipoTransporte, Long> porOpcion = viajeRepository.contarEleccionesPorOpcion(desde).stream()
                .collect(Collectors.toMap(EleccionesPorOpcionResponse::tipo, EleccionesPorOpcionResponse::cantidad));
        List<EleccionesPorOpcionResponse> eleccionesPorOpcion = Arrays.stream(TipoTransporte.values())
                .map(tipo -> new EleccionesPorOpcionResponse(tipo, porOpcion.getOrDefault(tipo, 0L)))
                .toList();

        return new EstadisticasResponse(busquedasPorDia, eleccionesPorOpcion);
    }

    /**
     * Devuelve una página de viajes con filtros avanzados para auditoría.
     */
    public Page<ViajeHistorialResponse> obtenerAuditoriaViajes(
            String username,
            String origen,
            String destino,
            LocalDateTime desde,
            LocalDateTime hasta,
            Boolean favorito,
            Pageable pageable)
    {
        Specification<Viaje> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (username != null && !username.isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("usuario").get("username")),
                        "%" + username.toLowerCase() + "%"
                ));
            }

            if (origen != null && !origen.isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("origen")),
                        "%" + origen.toLowerCase() + "%"
                ));
            }

            if (destino != null && !destino.isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("destino")),
                        "%" + destino.toLowerCase() + "%"
                ));
            }

            if (desde != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("fechaHora"), desde));
            }

            if (hasta != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("fechaHora"), hasta));
            }

            if (favorito != null) {
                predicates.add(criteriaBuilder.equal(root.get("favorito"), favorito));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return viajeRepository.findAll(spec, pageable).map(this::toResponse);
    }

    /** Devuelve el historial del usuario logueado, ordenado del más reciente al más viejo. */
    public List<ViajeHistorialResponse> obtenerHistorial(Usuario usuario, Long id)
    {
        verificarIdentidad(usuario, id);
        return viajeRepository.findByUsuarioIdOrderByFechaHoraDesc(usuario.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Borra un viaje del historial del usuario logueado. El viaje tiene que existir
     * (404 si no) y pertenecerle (403 si es de otro usuario).
     */
    public void borrarViaje(Usuario usuario, Long id, Long viajeId)
    {
        verificarIdentidad(usuario, id);

        Viaje viaje = viajeRepository.findById(viajeId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Viaje no encontrado"));

        if (!viaje.getUsuario().getId().equals(usuario.getId()))
        {
            throw new OperacionNoPermitidaException("No tenés permiso para borrar un viaje de otro usuario");
        }

        viajeRepository.delete(viaje);
    }

    /**
     * Calcula el viaje frecuente del usuario: el par origen-destino más repetido,
     * siempre que aparezca más de dos veces. Si no hay ninguno, devuelve vacío.
     */
    public Optional<ViajeFrecuenteResponse> obtenerViajeFrecuente(Usuario usuario, Long id)
    {
        verificarIdentidad(usuario, id);

        return viajeRepository.findByUsuarioIdOrderByFechaHoraDesc(usuario.getId()).stream()
                .collect(Collectors.groupingBy(
                        viaje -> viaje.getOrigen() + "||" + viaje.getDestino(),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() > 2)
                .max(Map.Entry.comparingByValue())
                .map(entry ->
                {
                    String[] partes = entry.getKey().split("\\|\\|", 2);
                    return new ViajeFrecuenteResponse(partes[0], partes[1], entry.getValue());
                });
    }

    /** Cuántos meses muestra el gráfico de Mi ahorro: los últimos seis, contando el actual. */
    public static final int MESES_DE_AHORRO = 6;

    /**
     * Calcula cuánto ahorró el usuario eligiendo opciones más baratas (RF32): el total desde
     * siempre y lo de cada uno de los últimos {@value #MESES_DE_AHORRO} meses.
     * <p>
     * El ahorro de un viaje es la opción más cara de esa búsqueda menos la que eligió. Los viajes
     * sin opción elegida ("solo consulta") no cuentan, porque no se sabe qué hubiera pagado.
     */
    public AhorroResponse obtenerAhorro(Usuario usuario, Long id)
    {
        verificarIdentidad(usuario, id);

        // Se suma por mes todo el historial; los viajes que no tienen ahorro calculable quedan afuera
        Map<YearMonth, BigDecimal> porMes = new HashMap<>();
        long viajes = 0;
        for (Viaje viaje : viajeRepository.findByUsuarioIdOrderByFechaHoraDesc(usuario.getId()))
        {
            Optional<BigDecimal> ahorro = calcularAhorro(viaje);
            if (ahorro.isPresent())
            {
                porMes.merge(YearMonth.from(viaje.getFechaHora()), ahorro.get(), BigDecimal::add);
                viajes++;
            }
        }

        BigDecimal total = porMes.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        // Para el gráfico van siempre los últimos meses en orden, con 0 los que no tuvieron ahorro
        YearMonth actual = YearMonth.now();
        List<AhorroPorMesResponse> ultimosMeses = new ArrayList<>();
        for (int atras = MESES_DE_AHORRO - 1; atras >= 0; atras--)
        {
            YearMonth mes = actual.minusMonths(atras);
            ultimosMeses.add(new AhorroPorMesResponse(mes.toString(), porMes.getOrDefault(mes, BigDecimal.ZERO)));
        }

        return new AhorroResponse(total, viajes, ultimosMeses);
    }

    // La opción más cara de la búsqueda menos la elegida. Vacío si no eligió nada o falta el precio
    // de lo que eligió (una app que no se pudo cotizar). Si eligió la más cara, el ahorro es 0
    private Optional<BigDecimal> calcularAhorro(Viaje viaje)
    {
        if (viaje.getTipoElegido() == null) return Optional.empty();

        BigDecimal elegido = switch (viaje.getTipoElegido())
        {
            case TAXI -> viaje.getPrecioTaxi();
            case UBER -> viaje.getPrecioUber();
            case DIDI -> viaje.getPrecioDidi();
        };
        if (elegido == null) return Optional.empty();

        return Stream.of(viaje.getPrecioTaxi(), viaje.getPrecioUber(), viaje.getPrecioDidi())
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .map(masCaro -> masCaro.subtract(elegido));
    }

    /**
     * Guarda el viaje calculado en el historial del usuario. Si no hay usuario
     * logueado (usuarioId null) no guarda nada. Cualquier error al persistir se
     * traga: el historial es secundario y no debe romper el cálculo del viaje.
     */
    public Viaje guardar(String origen, String destino, Long distanciaMetros, int tiempoMin,
                         BigDecimal precioTaxi, BigDecimal precioUber, BigDecimal precioDidi,
                         Long usuarioId, CalculoViajeRequest request)
    {
        if (usuarioId == null) return null;

        try
        {
            Optional<Usuario> usuarioOpt = usuarioRepository.findById(usuarioId);
            if (usuarioOpt.isPresent())
            {
                Usuario usuario = usuarioOpt.get();
                Viaje nuevoViaje = new Viaje();
                nuevoViaje.setOrigen(origen);
                nuevoViaje.setDestino(destino);
                nuevoViaje.setDistanciaEnMetros(distanciaMetros);
                nuevoViaje.setTiempoEstimadoMin(tiempoMin);
                nuevoViaje.setPrecioTaxi(precioTaxi);
                nuevoViaje.setPrecioUber(precioUber);
                nuevoViaje.setPrecioDidi(precioDidi);

                // Guardar coordenadas y Place IDs para optimización futura
                nuevoViaje.setOrigenPlaceId(request.origenPlaceId());
                nuevoViaje.setOrigenLat(request.origenLat());
                nuevoViaje.setOrigenLng(request.origenLng());
                nuevoViaje.setDestinoPlaceId(request.destinoPlaceId());
                nuevoViaje.setDestinoLat(request.destinoLat());
                nuevoViaje.setDestinoLng(request.destinoLng());

                nuevoViaje.setUsuario(usuario);

                Viaje guardado = viajeRepository.save(nuevoViaje);
                System.out.println("Viaje guardado automáticamente en el historial del usuario: " + usuario.getUsername());
                return guardado;
            }
        }
        catch (Exception e)
        {
            System.err.println("Error al guardar historial: " + e.getMessage());
        }
        return null;
    }

    /**
     * Registra el tipo de transporte que el usuario terminó eligiendo (RF10).
     * Valida que el viaje exista (404 si no) y que pertenezca al usuario (403).
     */
    @Transactional
    public void registrarEleccion(Long viajeId, TipoTransporte tipo, Long usuarioId)
    {
        Viaje viaje = viajeRepository.findById(viajeId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Viaje no encontrado"));

        if (!viaje.getUsuario().getId().equals(usuarioId))
        {
            throw new OperacionNoPermitidaException("No tenés permiso para modificar este viaje");
        }

        viaje.setTipoElegido(tipo);
        viajeRepository.save(viaje);
    }

    /** Convierte una entidad Viaje en el DTO que se devuelve al front. */
    public ViajeHistorialResponse toResponse(Viaje viaje)
    {
        return new ViajeHistorialResponse(
                viaje.getId(),
                viaje.getOrigen(),
                viaje.getDestino(),
                viaje.getDistanciaEnMetros(),
                viaje.getTiempoEstimadoMin(),
                viaje.getPrecioTaxi(),
                viaje.getPrecioUber(),
                viaje.getPrecioDidi(),
                viaje.getTipoElegido() != null ? viaje.getTipoElegido().name() : null,
                viaje.getFechaHora(),
                viaje.isFavorito(),
                viaje.getUsuario() != null ? viaje.getUsuario().getUsername() : null,
                viaje.getOrigenPlaceId(),
                viaje.getOrigenLat(),
                viaje.getOrigenLng(),
                viaje.getDestinoPlaceId(),
                viaje.getDestinoLat(),
                viaje.getDestinoLng()
        );
    }

    // Guard de pertenencia: el id del path tiene que ser el del usuario logueado.
    private void verificarIdentidad(Usuario usuario, Long id)
    {
        if (!usuario.getId().equals(id))
        {
            throw new OperacionNoPermitidaException("No tenés permiso para ver los viajes de otro usuario");
        }
    }
}
