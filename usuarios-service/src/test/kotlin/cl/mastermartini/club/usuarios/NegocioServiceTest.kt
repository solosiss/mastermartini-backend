package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class NegocioServiceTest {
    private val negocios = mockk<NegocioRepository>()
    private val servicio = NegocioService(negocios)

    @Test
    fun negocio_listar_soloComercial() {
        assertEquals(403, assertThrows<ApiException> { servicio.listar(CLIENTE_10) }.status.value())
        every { negocios.findAll() } returns listOf(negocioDe(10), negocioDe(11))
        assertEquals(listOf(10L, 11L), servicio.listar(ADMIN_MM).map { it.id })
    }

    @Test
    fun negocio_verificar_marcaVerificado() {
        val n = negocioDe(10)
        every { negocios.findById(10) } returns Optional.of(n)
        every { negocios.save(any()) } answers { firstArg() }
        assertTrue(servicio.verificar(ADMIN_MM, 10).verificado)
        assertTrue(n.verificado)
    }

    @Test
    fun negocio_rechazar_quitaLaVerificacionYSePuedeDeshacer() {
        every { negocios.findById(10) } returns Optional.of(negocioDe(10, verificado = true))
        every { negocios.save(any()) } answers { firstArg() }
        servicio.rechazar(ADMIN_MM, 10).let { assertTrue(it.rechazado && !it.verificado) }
        servicio.verificar(ADMIN_MM, 10).let { assertTrue(it.verificado && !it.rechazado) }
        assertEquals(403, assertThrows<ApiException> { servicio.rechazar(CLIENTE_10, 10) }.status.value())
    }

    @Test
    fun negocio_verificar_soloComercialYNegocioInexistenteDa404() {
        assertEquals(403, assertThrows<ApiException> { servicio.verificar(CLIENTE_10, 10) }.status.value())
        every { negocios.findById(55) } returns Optional.empty()
        assertEquals(404, assertThrows<ApiException> { servicio.verificar(ADMIN_MM, 55) }.status.value())
    }
}
