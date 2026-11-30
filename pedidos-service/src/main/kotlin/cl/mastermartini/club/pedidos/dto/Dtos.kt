package cl.mastermartini.club.pedidos.dto

import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import java.time.Instant

data class InsumoDto(val id: Long, val nombre: String)

data class ItemReq(val insumoId: Long, val cantidad: Int)
data class CrearPedidoRequest(val items: List<ItemReq>, val notas: String? = null, val direccionEnvio: String)
data class FijarLimiteRequest(val maxUnidadesMes: Int)

data class ItemDto(val insumoId: Long, val insumoNombre: String, val cantidad: Int)
data class PedidoDto(
    val id: Long, val negocioId: Long, val usuarioId: Long, val estado: EstadoPedido, val notas: String,
    val direccionEnvio: String, val creadoEn: Instant, val actualizadoEn: Instant, val items: List<ItemDto>
)
