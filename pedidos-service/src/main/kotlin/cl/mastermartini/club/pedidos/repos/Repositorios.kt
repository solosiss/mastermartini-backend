package cl.mastermartini.club.pedidos.repos

import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import cl.mastermartini.club.pedidos.entidades.LimiteNegocio
import cl.mastermartini.club.pedidos.entidades.Pedido
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface PedidoRepository : JpaRepository<Pedido, Long> {
    fun findByNegocioIdOrderByCreadoEnDesc(negocioId: Long): List<Pedido>
    fun findAllByOrderByCreadoEnDesc(): List<Pedido>
    fun existsByNegocioIdAndEstadoIn(negocioId: Long, estados: Collection<EstadoPedido>): Boolean

    @Query(
        "select cast(coalesce(sum(i.cantidad), 0) as integer) from Pedido p join p.items i " +
            "where p.negocioId = :negocioId and p.estado in :estados and p.creadoEn >= :desde and p.creadoEn < :hasta"
    )
    fun unidadesEnRango(
        @Param("negocioId") negocioId: Long,
        @Param("estados") estados: Collection<EstadoPedido>,
        @Param("desde") desde: Instant,
        @Param("hasta") hasta: Instant
    ): Int
}

interface LimiteNegocioRepository : JpaRepository<LimiteNegocio, Long>
