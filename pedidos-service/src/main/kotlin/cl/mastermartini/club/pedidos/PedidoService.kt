package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.pedidos.dto.CrearPedidoRequest
import cl.mastermartini.club.pedidos.dto.ItemDto
import cl.mastermartini.club.pedidos.dto.PedidoDto
import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import cl.mastermartini.club.pedidos.entidades.Pedido
import cl.mastermartini.club.pedidos.entidades.PedidoItem
import cl.mastermartini.club.pedidos.repos.PedidoRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.ZoneId

private const val MAX_POR_INSUMO = 10
private val ZONA = ZoneId.of("America/Santiago")
private val ESTADOS_QUE_CUENTAN = listOf(EstadoPedido.PENDIENTE, EstadoPedido.APROBADO, EstadoPedido.DESPACHADO, EstadoPedido.ENTREGADO)

fun Pedido.aDto() = PedidoDto(
    id!!, negocioId, usuarioId, estado, notas, direccionEnvio, creadoEn, actualizadoEn,
    items.map { ItemDto(it.insumoId, it.insumoNombre, it.cantidad) }
)

@Service
@Transactional
class PedidoService(
    private val pedidos: PedidoRepository,
    private val limites: LimiteService,
    private val catalogo: CatalogoClient,
    private val clock: Clock
) {
    fun crear(c: Claims, token: String, req: CrearPedidoRequest): PedidoDto {
        if (c.rol != Rol.CLIENTE) throw sinPermiso()
        if (!c.verificado) throw ApiException(HttpStatus.FORBIDDEN, "NEGOCIO_NO_VERIFICADO", "Tu negocio aún no está verificado por Master Martini.")
        val negocioId = c.negocioId!!
        if (req.items.isEmpty()) throw invalido("DATOS_INVALIDOS", "El pedido necesita al menos un insumo.")
        if (req.direccionEnvio.isBlank()) throw invalido("DATOS_INVALIDOS", "Indica la dirección de envío.")
        if (req.items.any { it.cantidad !in 1..MAX_POR_INSUMO }) throw cantidadInvalida()

        val porInsumo = LinkedHashMap<Long, Int>()
        req.items.forEach { porInsumo.merge(it.insumoId, it.cantidad, Int::plus) }
        if (porInsumo.values.any { it > MAX_POR_INSUMO }) throw cantidadInvalida()

        val items = porInsumo.map { (id, cantidad) ->
            val insumo = catalogo.obtenerInsumo(id, token)
                ?: throw ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUMO_INEXISTENTE", "El insumo $id no existe.")
            PedidoItem(insumoId = id, insumoNombre = insumo.nombre, cantidad = cantidad)
        }

        val total = items.sumOf { it.cantidad }
        val ahora = clock.instant()
        val inicioMes = ahora.atZone(ZONA).toLocalDate().withDayOfMonth(1)
        val usadas = pedidos.unidadesEnRango(
            negocioId, ESTADOS_QUE_CUENTAN, inicioMes.atStartOfDay(ZONA).toInstant(), inicioMes.plusMonths(1).atStartOfDay(ZONA).toInstant()
        )
        val tope = limites.obtener(negocioId)
        if (usadas + total > tope) {
            throw ApiException(HttpStatus.CONFLICT, "TOPE_MENSUAL", "Superas el tope mensual de muestras ($usadas de $tope usadas este mes).")
        }

        // Después del tope, para no pedirle que pague un pedido que igual se rechazaría
        if (!pedidos.existsByNegocioIdAndEstadoIn(negocioId, ESTADOS_QUE_CUENTAN)) {
            if (total > 1) throw ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "PRIMERA_MUESTRA", "Tu primera muestra es gratis y es de una sola unidad. Deja solo 1 para continuar.")
        } else if (req.metodoPago == null) {
            throw ApiException(HttpStatus.PAYMENT_REQUIRED, "PAGO_REQUERIDO", "Ya usaste tu muestra gratis. Elige un medio de pago para continuar.")
        }

        return pedidos.save(
            Pedido(
                negocioId = negocioId, usuarioId = c.usuarioId,
                estado = EstadoPedido.PENDIENTE,
                notas = req.notas?.trim().orEmpty(), direccionEnvio = req.direccionEnvio.trim(),
                creadoEn = ahora, actualizadoEn = ahora, items = items.toMutableList()
            )
        ).aDto()
    }

    @Transactional(readOnly = true)
    fun listar(c: Claims): List<PedidoDto> = when (c.rol) {
        Rol.ADMIN -> pedidos.findAllByOrderByCreadoEnDesc()
        Rol.CLIENTE -> pedidos.findByNegocioIdOrderByCreadoEnDesc(c.negocioId!!)
    }.map { it.aDto() }

    fun aprobar(c: Claims, id: Long) = cambiar(c, id, Rol.ADMIN, EstadoPedido.PENDIENTE, EstadoPedido.APROBADO)
    fun rechazar(c: Claims, id: Long) = cambiar(c, id, Rol.ADMIN, EstadoPedido.PENDIENTE, EstadoPedido.RECHAZADO)
    fun despachar(c: Claims, id: Long) = cambiar(c, id, Rol.ADMIN, EstadoPedido.APROBADO, EstadoPedido.DESPACHADO)

    /** El ADMIN mueve el pedido entre los estados que ocupan cupo, en cualquier orden. Rechazados y cancelados no reviven. */
    fun cambiarEstado(c: Claims, id: Long, hacia: EstadoPedido): PedidoDto {
        if (c.rol != Rol.ADMIN) throw sinPermiso()
        val p = buscar(c, id)
        if (p.estado !in ESTADOS_QUE_CUENTAN || hacia !in ESTADOS_QUE_CUENTAN) throw estadoInvalido(p.estado)
        return guardar(p, hacia)
    }

    fun cancelar(c: Claims, id: Long): PedidoDto {
        if (c.rol != Rol.CLIENTE) throw sinPermiso()
        val p = buscar(c, id)
        if (p.estado != EstadoPedido.PENDIENTE) throw estadoInvalido(p.estado)
        if (p.usuarioId != c.usuarioId) throw sinPermiso()
        return guardar(p, EstadoPedido.CANCELADO)
    }

    private fun cambiar(c: Claims, id: Long, rolPermitido: Rol, desde: EstadoPedido, hacia: EstadoPedido): PedidoDto {
        if (c.rol != rolPermitido) throw sinPermiso()
        val p = buscar(c, id)
        if (p.estado != desde) throw estadoInvalido(p.estado)
        return guardar(p, hacia)
    }

    private fun guardar(p: Pedido, estado: EstadoPedido): PedidoDto {
        p.estado = estado
        p.actualizadoEn = clock.instant()
        return pedidos.save(p).aDto()
    }

    /** Un pedido de otro negocio responde como si no existiera; solo el ADMIN ve todos. */
    private fun buscar(c: Claims, id: Long): Pedido {
        val p = pedidos.findById(id).orElse(null)
        if (p == null || (c.rol != Rol.ADMIN && p.negocioId != c.negocioId)) throw noEncontrado()
        return p
    }

    private fun invalido(codigo: String, mensaje: String) = ApiException(HttpStatus.BAD_REQUEST, codigo, mensaje)
    private fun cantidadInvalida() = invalido("CANTIDAD_INVALIDA", "La cantidad por insumo debe ser de 1 a $MAX_POR_INSUMO.")
    private fun estadoInvalido(actual: EstadoPedido) = ApiException(HttpStatus.CONFLICT, "ESTADO_INVALIDO", "El pedido está $actual y no admite esa acción.")
}
