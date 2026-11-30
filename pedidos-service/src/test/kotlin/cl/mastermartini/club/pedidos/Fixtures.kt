package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import cl.mastermartini.club.pedidos.entidades.Pedido
import cl.mastermartini.club.pedidos.entidades.PedidoItem
import java.time.Instant

val ADMIN_10 = Claims(1, Rol.ADMIN, 10, true)
val ENCARGADO_10 = Claims(2, Rol.ENCARGADO, 10, true)
val ENCARGADO_SIN_VERIFICAR = Claims(2, Rol.ENCARGADO, 10, false)
val EMPLEADO_10 = Claims(3, Rol.EMPLEADO, 10, true)
val OTRO_ENCARGADO_10 = Claims(4, Rol.ENCARGADO, 10, true)
val ADMIN_11 = Claims(50, Rol.ADMIN, 11, true)
val COMERCIAL = Claims(99, Rol.COMERCIAL, null, true)

fun pedidoDe(id: Long, estado: EstadoPedido, negocioId: Long = 10, usuarioId: Long = 2) = Pedido(
    id = id, negocioId = negocioId, usuarioId = usuarioId, estado = estado, notas = "", direccionEnvio = "Calle 1",
    creadoEn = Instant.parse("2026-11-01T12:00:00Z"), actualizadoEn = Instant.parse("2026-11-01T12:00:00Z"),
    items = mutableListOf(PedidoItem(insumoId = 1, insumoNombre = "Insumo 1", cantidad = 2))
)
