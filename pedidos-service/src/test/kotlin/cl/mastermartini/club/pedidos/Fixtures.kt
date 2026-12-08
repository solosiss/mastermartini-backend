package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import cl.mastermartini.club.pedidos.entidades.Pedido
import cl.mastermartini.club.pedidos.entidades.PedidoItem
import java.time.Instant

val CLIENTE_10 = Claims(2, Rol.CLIENTE, 10, true) // id 2 = autor por defecto de pedidoDe()
val CLIENTE_SIN_VERIFICAR = Claims(2, Rol.CLIENTE, 10, false)
val OTRO_CLIENTE_10 = Claims(4, Rol.CLIENTE, 10, true)
val CLIENTE_11 = Claims(50, Rol.CLIENTE, 11, true)
val ADMIN_MM = Claims(99, Rol.ADMIN, null, true)

fun pedidoDe(id: Long, estado: EstadoPedido, negocioId: Long = 10, usuarioId: Long = 2) = Pedido(
    id = id, negocioId = negocioId, usuarioId = usuarioId, estado = estado, notas = "", direccionEnvio = "Calle 1",
    creadoEn = Instant.parse("2026-11-01T12:00:00Z"), actualizadoEn = Instant.parse("2026-11-01T12:00:00Z"),
    items = mutableListOf(PedidoItem(insumoId = 1, insumoNombre = "Insumo 1", cantidad = 2))
)
