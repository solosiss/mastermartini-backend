package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.pedidos.entidades.LimiteNegocio
import cl.mastermartini.club.pedidos.repos.LimiteNegocioRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class LimiteServiceTest {
    private val limites = mockk<LimiteNegocioRepository>()
    private val servicio = LimiteService(limites)

    @Test
    fun limite_sinFila_creaLaFilaConDefault30() {
        val guardada = slot<LimiteNegocio>()
        every { limites.findById(10) } returns Optional.empty()
        every { limites.save(capture(guardada)) } answers { guardada.captured }
        assertEquals(30, servicio.obtener(10))
        assertEquals(10L, guardada.captured.negocioId)
        assertEquals(30, guardada.captured.maxUnidadesMes)
    }

    @Test
    fun limite_existente_seDevuelveSinCrearOtra() {
        every { limites.findById(10) } returns Optional.of(LimiteNegocio(10, 12))
        assertEquals(12, servicio.obtener(10))
    }

    @Test
    fun limite_fijar_soloComercialYNoNegativo() {
        assertEquals(403, assertThrows<ApiException> { servicio.fijar(ADMIN_10, 10, 50) }.status.value())
        assertEquals(400, assertThrows<ApiException> { servicio.fijar(COMERCIAL, 10, -1) }.status.value())
        every { limites.findById(10) } returns Optional.of(LimiteNegocio(10, 12))
        every { limites.save(any()) } answers { firstArg() }
        assertEquals(50, servicio.fijar(COMERCIAL, 10, 50))
    }

    @Test
    fun limite_consultar_adminDeOtroNegocio_da404_yEmpleado_da403() {
        assertEquals(404, assertThrows<ApiException> { servicio.consultar(ADMIN_10, 11) }.status.value())
        assertEquals(403, assertThrows<ApiException> { servicio.consultar(EMPLEADO_10, 10) }.status.value())
        every { limites.findById(11) } returns Optional.of(LimiteNegocio(11, 20))
        assertEquals(20, servicio.consultar(COMERCIAL, 11))
    }
}
