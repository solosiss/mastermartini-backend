package cl.mastermartini.club.pedidos.dto

import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import java.time.Instant

data class InsumoDto(val id: Long, val nombre: String)

data class ItemReq(val insumoId: Long, val cantidad: Int)
enum class MetodoPago { CREDITO, DEBITO, WEBPAY }

// shortcut: el pago es simulado ($0): basta con que venga el método. Con cobros reales hay que verificar la transacción en el servidor.
data class CrearPedidoRequest(val items: List<ItemReq>, val notas: String? = null, val direccionEnvio: String, val metodoPago: MetodoPago? = null)
data class FijarLimiteRequest(val maxUnidadesMes: Int)

data class ItemDto(val insumoId: Long, val insumoNombre: String, val cantidad: Int)
data class PedidoDto(
    val id: Long, val negocioId: Long, val usuarioId: Long, val estado: EstadoPedido, val notas: String,
    val direccionEnvio: String, val creadoEn: Instant, val actualizadoEn: Instant, val items: List<ItemDto>
)
