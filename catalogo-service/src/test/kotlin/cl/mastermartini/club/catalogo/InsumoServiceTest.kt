package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.InsumoRequest
import cl.mastermartini.club.catalogo.entidades.Insumo
import cl.mastermartini.club.catalogo.repos.InsumoRepository
import cl.mastermartini.club.common.ApiException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class InsumoServiceTest {
    private val insumos = mockk<InsumoRepository>()
    private val servicio = InsumoService(insumos)

    @Test
    fun insumos_listaSoloActivos() {
        every { insumos.findByActivoTrueOrderById() } returns listOf(insumoDe(1), insumoDe(2))
        assertEquals(listOf(1L, 2L), servicio.listar().map { it.id })
    }

    @Test
    fun insumo_inexistenteOInactivo_da404() {
        every { insumos.findById(9) } returns Optional.empty()
        every { insumos.findById(3) } returns Optional.of(insumoDe(3, activo = false))
        assertEquals(404, assertThrows<ApiException> { servicio.obtener(9) }.status.value())
        assertEquals(404, assertThrows<ApiException> { servicio.obtener(3) }.status.value())
    }

    @Test
    fun insumo_activo_seDevuelveConSusCampos() {
        every { insumos.findById(1) } returns Optional.of(insumoDe(1))
        val dto = servicio.obtener(1)
        assertEquals("Insumo 1", dto.nombre)
        assertEquals("prod_1", dto.clave)
    }

    private fun req(nombre: String = "Crema Nueva") = InsumoRequest(nombre, "Descripción", imagenRecurso = null, imagenMediaId = 336)

    @Test
    fun crearInsumo_porNoComercial_da403() {
        assertEquals(403, assertThrows<ApiException> { servicio.crear(ADMIN_10, req()) }.status.value())
    }

    @Test
    fun crearInsumo_guardaConClaveGeneradaActivoYMedia() {
        val guardado = slot<Insumo>()
        every { insumos.existsByClave("prod_crema_nueva") } returns false
        every { insumos.save(capture(guardado)) } answers { guardado.captured.also { it.id = 8 } }
        val dto = servicio.crear(COMERCIAL, req())
        assertEquals("prod_crema_nueva", guardado.captured.clave)
        assertEquals(336L, guardado.captured.imagenMediaId)
        assertTrue(guardado.captured.activo)
        assertEquals(8L, dto.id)
    }

    @Test
    fun crearInsumo_claveRepetida_da409() {
        every { insumos.existsByClave("prod_crema_nueva") } returns true
        assertEquals(409, assertThrows<ApiException> { servicio.crear(COMERCIAL, req()) }.status.value())
    }

    @Test
    fun crearInsumo_nombreVacio_da400() {
        assertEquals(400, assertThrows<ApiException> { servicio.crear(COMERCIAL, req(nombre = "  ")) }.status.value())
    }

    @Test
    fun actualizarInsumo_cambiaCamposYDa404SiNoExiste() {
        val i = insumoDe(1)
        every { insumos.findById(1) } returns Optional.of(i)
        every { insumos.findById(9) } returns Optional.empty()
        every { insumos.save(any()) } answers { firstArg() }
        servicio.actualizar(COMERCIAL, 1, req(nombre = "Otro nombre"))
        assertEquals("Otro nombre", i.nombre)
        assertEquals(336L, i.imagenMediaId)
        assertEquals(404, assertThrows<ApiException> { servicio.actualizar(COMERCIAL, 9, req()) }.status.value())
    }

    @Test
    fun borrarInsumo_hacePasarAActivoFalse() {
        val i = insumoDe(1)
        every { insumos.findById(1) } returns Optional.of(i)
        every { insumos.save(any()) } answers { firstArg() }
        servicio.borrar(COMERCIAL, 1)
        assertFalse(i.activo)
        assertEquals(403, assertThrows<ApiException> { servicio.borrar(EMPLEADO_10, 1) }.status.value())
    }
}
