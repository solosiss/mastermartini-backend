package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.pedidos.dto.CrearPedidoRequest
import cl.mastermartini.club.pedidos.dto.InsumoDto
import cl.mastermartini.club.pedidos.dto.ItemReq
import cl.mastermartini.club.pedidos.dto.MetodoPago
import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import cl.mastermartini.club.pedidos.entidades.Pedido
import cl.mastermartini.club.pedidos.repos.PedidoRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Optional

class PedidoServiceTest {
    private val pedidos = mockk<PedidoRepository>()
    private val limites = mockk<LimiteService>()
    private val catalogo = CatalogoClient { id, _ -> if (id in 1..5) InsumoDto(id, "Insumo $id") else null }

    private fun servicio(ahora: String = "2026-11-21T15:00:00Z") =
        PedidoService(pedidos, limites, catalogo, Clock.fixed(Instant.parse(ahora), ZoneOffset.UTC))

    private fun req(vararg items: Pair<Long, Int>, direccion: String = "Calle 1 #23", pago: MetodoPago? = MetodoPago.WEBPAY) =
        CrearPedidoRequest(items.map { ItemReq(it.first, it.second) }, notas = " con prisa ", direccionEnvio = direccion, metodoPago = pago)

    private fun preparar(tope: Int = 30, usadas: Int = 0, primera: Boolean = false) {
        every { pedidos.existsByNegocioIdAndEstadoIn(10, any()) } returns !primera
        every { limites.obtener(10) } returns tope
        every { pedidos.unidadesEnRango(10, any(), any(), any()) } returns usadas
        every { pedidos.save(any()) } answers { firstArg<Pedido>().also { if (it.id == null) it.id = 100 } }
    }

    private fun codigo(bloque: () -> Unit) = assertThrows<ApiException> { bloque() }

    @Test
    fun crear_negocioNoVerificado_da403() {
        val e = codigo { servicio().crear(CLIENTE_SIN_VERIFICAR, "tk", req(1L to 1)) }
        assertEquals(403, e.status.value())
        assertEquals("NEGOCIO_NO_VERIFICADO", e.codigo)
    }

    @Test
    fun crear_admin_da403() {
        assertEquals(403, codigo { servicio().crear(ADMIN_MM, "tk", req(1L to 1)) }.status.value())
    }

    @Test
    fun crear_cantidadCeroOnceONegativa_seRechaza() {
        preparar()
        for (c in listOf(0, 11, -3)) assertEquals("CANTIDAD_INVALIDA", codigo { servicio().crear(CLIENTE_10, "tk", req(1L to c)) }.codigo)
        verify(exactly = 0) { pedidos.save(any()) }
    }

    @Test
    fun crear_mismoInsumoRepetidoQueSumaMasDe10_seRechaza() {
        preparar()
        assertEquals("CANTIDAD_INVALIDA", codigo { servicio().crear(CLIENTE_10, "tk", req(1L to 6, 1L to 6)) }.codigo)
    }

    @Test
    fun crear_mismoInsumoRepetidoQueNoSuperaDiez_seUneEnUnSoloItem() {
        preparar()
        val dto = servicio().crear(CLIENTE_10, "tk", req(1L to 5, 1L to 3, 2L to 1))
        assertEquals(listOf(1L to 8, 2L to 1), dto.items.map { it.insumoId to it.cantidad })
    }

    @Test
    fun crear_insumoInexistente_da422() {
        preparar()
        assertEquals(422, codigo { servicio().crear(CLIENTE_10, "tk", req(77L to 1)) }.status.value())
    }

    @Test
    fun crear_sinItemsODireccionVacia_da400() {
        preparar()
        assertEquals(400, codigo { servicio().crear(CLIENTE_10, "tk", req()) }.status.value())
        assertEquals(400, codigo { servicio().crear(CLIENTE_10, "tk", req(1L to 1, direccion = "  ")) }.status.value())
    }

    @Test
    fun crear_pedidoDelCliente_naceComoPendienteConDatosDelToken() {
        preparar()
        val guardado = slot<Pedido>()
        every { pedidos.save(capture(guardado)) } answers { guardado.captured.also { it.id = 100 } }
        val dto = servicio().crear(CLIENTE_10, "tk", req(1L to 2))
        assertEquals(EstadoPedido.PENDIENTE, dto.estado)
        assertEquals(10L, guardado.captured.negocioId)
        assertEquals(2L, guardado.captured.usuarioId)
        assertEquals("con prisa", guardado.captured.notas)
        assertEquals("Insumo 1", dto.items.single().insumoNombre)
    }

    @Test
    fun crear_primeraMuestra_esGratis() {
        preparar(primera = true)
        assertEquals(EstadoPedido.PENDIENTE, servicio().crear(CLIENTE_10, "tk", req(1L to 1, pago = null)).estado)
    }

    @Test
    fun crear_primeraConMasDeUnaUnidad_seRechazaAunquePague() {
        preparar(primera = true)
        assertEquals("PRIMERA_MUESTRA", codigo { servicio().crear(CLIENTE_10, "tk", req(1L to 2)) }.codigo)
        assertEquals("PRIMERA_MUESTRA", codigo { servicio().crear(CLIENTE_10, "tk", req(1L to 1, 2L to 1, pago = null)) }.codigo)
        verify(exactly = 0) { pedidos.save(any()) }
    }

    @Test
    fun crear_segundaSinMedioDePago_da402_yConPagoSeCrea() {
        preparar()
        val e = codigo { servicio().crear(CLIENTE_10, "tk", req(1L to 1, pago = null)) }
        assertEquals(402, e.status.value())
        assertEquals("PAGO_REQUERIDO", e.codigo)
        verify(exactly = 0) { pedidos.save(any()) }
        MetodoPago.entries.forEach { assertEquals(EstadoPedido.PENDIENTE, servicio().crear(CLIENTE_10, "tk", req(1L to 1, pago = it)).estado) }
    }

    @Test
    fun crear_superaTopeMensual_da409_peroExactamenteElTopeSeAcepta() {
        preparar(tope = 30, usadas = 28)
        assertEquals("TOPE_MENSUAL", codigo { servicio().crear(CLIENTE_10, "tk", req(1L to 5)) }.codigo)
        preparar(tope = 30, usadas = 25)
        assertEquals(EstadoPedido.PENDIENTE, servicio().crear(CLIENTE_10, "tk", req(1L to 5)).estado)
    }

    @Test
    fun tope_31DiciembreA2330Santiago_cuentaEnDiciembre() {
        preparar()
        val desde = slot<Instant>()
        val hasta = slot<Instant>()
        every { pedidos.unidadesEnRango(10, any(), capture(desde), capture(hasta)) } returns 0
        // 2027-01-01T02:30Z = 31/dic/2026 23:30 en Santiago (UTC-3, horario de verano)
        servicio(ahora = "2027-01-01T02:30:00Z").crear(CLIENTE_10, "tk", req(1L to 1))
        assertEquals(Instant.parse("2026-12-01T03:00:00Z"), desde.captured)
        assertEquals(Instant.parse("2027-01-01T03:00:00Z"), hasta.captured)
    }

    @Test
    fun tope_cuentaSoloPendienteAprobadoYDespachado() {
        preparar()
        val estados = slot<Collection<EstadoPedido>>()
        every { pedidos.unidadesEnRango(10, capture(estados), any(), any()) } returns 0
        servicio().crear(CLIENTE_10, "tk", req(1L to 1))
        assertEquals(setOf(EstadoPedido.PENDIENTE, EstadoPedido.APROBADO, EstadoPedido.DESPACHADO, EstadoPedido.ENTREGADO), estados.captured.toSet())
    }

    private fun conPedido(estado: EstadoPedido, negocioId: Long = 10, usuarioId: Long = 2): Pedido {
        val p = pedidoDe(7, estado, negocioId, usuarioId)
        every { pedidos.findById(7) } returns Optional.of(p)
        every { pedidos.save(any()) } answers { firstArg() }
        return p
    }

    @Test
    fun aprobar_cambiaDePendienteAAprobado() {
        val p = conPedido(EstadoPedido.PENDIENTE)
        assertEquals(EstadoPedido.APROBADO, servicio().aprobar(ADMIN_MM, 7).estado)
        assertEquals(EstadoPedido.APROBADO, p.estado)
    }

    @Test
    fun aprobar_dosVeces_da409YNoCambiaElEstado() {
        val p = conPedido(EstadoPedido.PENDIENTE)
        servicio().aprobar(ADMIN_MM, 7)
        assertEquals("ESTADO_INVALIDO", codigo { servicio().aprobar(ADMIN_MM, 7) }.codigo)
        assertEquals(EstadoPedido.APROBADO, p.estado)
    }

    @Test
    fun aprobar_pedidoInexistente_da404() {
        every { pedidos.findById(7) } returns Optional.empty()
        assertEquals(404, codigo { servicio().aprobar(ADMIN_MM, 7) }.status.value())
    }

    @Test
    fun admin_apruebaPedidosDeCualquierNegocio() {
        conPedido(EstadoPedido.PENDIENTE, negocioId = 11)
        assertEquals(EstadoPedido.APROBADO, servicio().aprobar(ADMIN_MM, 7).estado)
    }

    @Test
    fun aprobarRechazarYDespachar_soloAdmin() {
        conPedido(EstadoPedido.APROBADO)
        assertEquals(403, codigo { servicio().aprobar(CLIENTE_10, 7) }.status.value())
        assertEquals(403, codigo { servicio().rechazar(CLIENTE_10, 7) }.status.value())
        assertEquals(403, codigo { servicio().despachar(CLIENTE_10, 7) }.status.value())
    }

    @Test
    fun rechazar_soloDesdePendiente() {
        val p = conPedido(EstadoPedido.PENDIENTE)
        assertEquals(EstadoPedido.RECHAZADO, servicio().rechazar(ADMIN_MM, 7).estado)
        p.estado = EstadoPedido.DESPACHADO
        assertEquals("ESTADO_INVALIDO", codigo { servicio().rechazar(ADMIN_MM, 7) }.codigo)
    }

    @Test
    fun cambiarEstado_elAdminMueveEntreEstadosActivosEnCualquierOrden() {
        conPedido(EstadoPedido.PENDIENTE)
        listOf(EstadoPedido.DESPACHADO, EstadoPedido.ENTREGADO, EstadoPedido.APROBADO, EstadoPedido.PENDIENTE).forEach {
            assertEquals(it, servicio().cambiarEstado(ADMIN_MM, 7, it).estado)
        }
    }

    @Test
    fun cambiarEstado_noReviveNiCierraPedidos() {
        val p = conPedido(EstadoPedido.PENDIENTE)
        assertEquals("ESTADO_INVALIDO", codigo { servicio().cambiarEstado(ADMIN_MM, 7, EstadoPedido.CANCELADO) }.codigo)
        p.estado = EstadoPedido.RECHAZADO
        assertEquals("ESTADO_INVALIDO", codigo { servicio().cambiarEstado(ADMIN_MM, 7, EstadoPedido.ENTREGADO) }.codigo)
    }

    @Test
    fun cambiarEstado_soloAdmin() {
        conPedido(EstadoPedido.PENDIENTE)
        assertEquals(403, codigo { servicio().cambiarEstado(CLIENTE_10, 7, EstadoPedido.ENTREGADO) }.status.value())
    }

    @Test
    fun despachar_soloDesdeAprobado() {
        val p = conPedido(EstadoPedido.PENDIENTE)
        assertEquals("ESTADO_INVALIDO", codigo { servicio().despachar(ADMIN_MM, 7) }.codigo)
        p.estado = EstadoPedido.APROBADO
        assertEquals(EstadoPedido.DESPACHADO, servicio().despachar(ADMIN_MM, 7).estado)
    }

    @Test
    fun cancelar_soloPendientePorSuCreadorCliente() {
        val p = conPedido(EstadoPedido.PENDIENTE, usuarioId = 2)
        assertEquals(403, codigo { servicio().cancelar(OTRO_CLIENTE_10, 7) }.status.value())
        assertEquals(403, codigo { servicio().cancelar(ADMIN_MM, 7) }.status.value())
        assertEquals(EstadoPedido.CANCELADO, servicio().cancelar(CLIENTE_10, 7).estado)
        p.estado = EstadoPedido.APROBADO
        assertEquals("ESTADO_INVALIDO", codigo { servicio().cancelar(CLIENTE_10, 7) }.codigo)
    }

    @Test
    fun cancelar_pedidoDeOtroNegocio_da404() {
        conPedido(EstadoPedido.PENDIENTE, negocioId = 11)
        assertEquals(404, codigo { servicio().cancelar(CLIENTE_10, 7) }.status.value())
        assertEquals(404, codigo { servicio().cancelar(CLIENTE_11.copy(negocioId = 12), 7) }.status.value())
    }

    @Test
    fun listar_adminVeTodos_ClienteSoloSuNegocioDelToken() {
        every { pedidos.findAllByOrderByCreadoEnDesc() } returns listOf(pedidoDe(1, EstadoPedido.PENDIENTE), pedidoDe(2, EstadoPedido.APROBADO, negocioId = 11))
        every { pedidos.findByNegocioIdOrderByCreadoEnDesc(10) } returns listOf(pedidoDe(1, EstadoPedido.PENDIENTE))
        assertEquals(2, servicio().listar(ADMIN_MM).size)
        assertEquals(listOf(1L), servicio().listar(CLIENTE_10).map { it.id })
        verify(exactly = 0) { pedidos.findByNegocioIdOrderByCreadoEnDesc(neq(10)) }
    }
}
