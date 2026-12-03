package com.example.movilidadmdq.repository;

import com.example.movilidadmdq.dto.BusquedasPorDiaResponse;
import com.example.movilidadmdq.dto.DestinoPopularResponse;
import com.example.movilidadmdq.dto.EleccionesPorOpcionResponse;
import com.example.movilidadmdq.model.Viaje;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Acceso a la base de datos para el historial de viajes.
 * <p>
 * Hereda de {@link JpaRepository} las operaciones básicas y de
 * {@link JpaSpecificationExecutor} la capacidad de armar filtros dinámicos, que
 * usa la pantalla de auditoría del administrador.
 */
public interface ViajeRepository extends JpaRepository<Viaje, Long>, JpaSpecificationExecutor<Viaje>
{
    /** Viajes de un usuario, del más nuevo al más viejo (para mostrar el historial). */
    List<Viaje> findByUsuarioIdOrderByFechaHoraDesc(Long usuarioId);

    /** Solo los viajes que el usuario marcó como favoritos. */
    List<Viaje> findByUsuarioIdAndFavoritoTrue(Long usuarioId);

    /**
     * Ranking de destinos más consultados (estadística de admin).
     * <p>
     * Es una consulta de agregación: filtra por rango de fechas, agrupa por
     * destino, cuenta cuántas veces aparece cada uno y arma directamente los
     * {@link DestinoPopularResponse} ordenados de mayor a menor.
     * <p>
     * Las dos fechas llegan siempre con valor, porque las completa el service. No se puede usar
     * ":fecha IS NULL": PostgreSQL no puede adivinar el tipo de un parámetro nulo y responde
     * "could not determine data type of parameter" (500) en vez de no filtrar.
     */
    @Query("SELECT new com.example.movilidadmdq.dto.DestinoPopularResponse(v.destino, COUNT(v)) " +
           "FROM Viaje v " +
           "WHERE v.fechaHora >= :desde " +
           "AND v.fechaHora <= :hasta " +
           "GROUP BY v.destino " +
           "ORDER BY COUNT(v) DESC")
    List<DestinoPopularResponse> findPopularDestinations(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            Pageable pageable);

    /**
     * Cuántas búsquedas hubo cada día desde una fecha (estadística de admin, RF33).
     * <p>
     * Corta la hora de cada viaje (cast a LocalDate) para agrupar el día entero. Los días sin
     * búsquedas no aparecen: el service los completa con 0 para que el gráfico no salte días.
     */
    @Query("SELECT new com.example.movilidadmdq.dto.BusquedasPorDiaResponse(CAST(v.fechaHora AS LocalDate), COUNT(v)) " +
           "FROM Viaje v " +
           "WHERE v.fechaHora >= :desde " +
           "GROUP BY CAST(v.fechaHora AS LocalDate) " +
           "ORDER BY CAST(v.fechaHora AS LocalDate)")
    List<BusquedasPorDiaResponse> contarBusquedasPorDia(@Param("desde") LocalDateTime desde);

    /**
     * Cuántas veces se eligió cada opción desde una fecha (estadística de admin, RF33).
     * <p>
     * Solo cuenta los viajes donde el usuario tocó una opción: los que quedaron en "solo consulta"
     * no tienen tipo elegido. Las opciones que nadie eligió no aparecen y las completa el service.
     */
    @Query("SELECT new com.example.movilidadmdq.dto.EleccionesPorOpcionResponse(v.tipoElegido, COUNT(v)) " +
           "FROM Viaje v " +
           "WHERE v.fechaHora >= :desde " +
           "AND v.tipoElegido IS NOT NULL " +
           "GROUP BY v.tipoElegido")
    List<EleccionesPorOpcionResponse> contarEleccionesPorOpcion(@Param("desde") LocalDateTime desde);
}
