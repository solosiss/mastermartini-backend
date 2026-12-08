package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.LeccionRequest
import cl.mastermartini.club.catalogo.entidades.Leccion
import cl.mastermartini.club.catalogo.repos.InsumoRepository
import cl.mastermartini.club.catalogo.repos.LeccionRepository
import cl.mastermartini.club.catalogo.repos.ProgresoRepository
import cl.mastermartini.club.catalogo.repos.RecetaRepository
import cl.mastermartini.club.common.ApiException
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verifyOrder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class LeccionAdminServiceTest {
    private val lecciones = mockk<LeccionRepository>()
    private val insumos = mockk<InsumoRepository>()
    private val recetas = mockk<RecetaRepository>()
    private val progresos = mockk<ProgresoRepository>()
    private val servicio = LeccionAdminService(lecciones, insumos, recetas, progresos)

    private fun req(ids: List<Long> = listOf(1, 2)) =
        LeccionRequest("Nueva lección", "Desc", "Recetas", "Chef", "abc123", "Básico", listOf("GELATERIA", "RETAIL"), ids)

    @Test
    fun leccion_crear_porNoComercial_da403() {
        assertEquals(403, assertThrows<ApiException> { servicio.crear(CLIENTE_10, req()) }.status.value())
    }

    @Test
    fun leccion_crear_guardaConSusInsumosYRubros() {
        val guardada = slot<Leccion>()
        every { insumos.findAllById(listOf(1L, 2L)) } returns listOf(insumoDe(1), insumoDe(2))
        every { lecciones.save(capture(guardada)) } answers { guardada.captured.also { it.id = 11 } }
        val dto = servicio.crear(ADMIN_MM, req())
        assertEquals("GELATERIA,RETAIL", guardada.captured.recomendadoPara)
        assertEquals(setOf(1L, 2L), guardada.captured.insumos.map { it.id }.toSet())
        assertEquals(11L, dto.id)
    }

    @Test
    fun leccion_crear_conInsumoInexistente_da422() {
        every { insumos.findAllById(listOf(1L, 2L)) } returns listOf(insumoDe(1))
        assertEquals(422, assertThrows<ApiException> { servicio.crear(ADMIN_MM, req()) }.status.value())
    }

    @Test
    fun leccion_actualizar_cambiaCamposYDa404SiNoExiste() {
        val l = leccionDe(1)
        every { lecciones.findById(1) } returns Optional.of(l)
        every { lecciones.findById(9) } returns Optional.empty()
        every { recetas.findById(1) } returns Optional.empty()
        every { insumos.findAllById(listOf(1L, 2L)) } returns listOf(insumoDe(1), insumoDe(2))
        every { lecciones.save(any()) } answers { firstArg() }
        servicio.actualizar(ADMIN_MM, 1, req())
        assertEquals("Nueva lección", l.titulo)
        assertEquals(404, assertThrows<ApiException> { servicio.actualizar(ADMIN_MM, 9, req()) }.status.value())
    }

    @Test
    fun leccion_borrar_quitaPrimeroRecetaYProgreso() {
        every { lecciones.existsById(1) } returns true
        every { recetas.existsById(1) } returns true
        every { recetas.deleteById(1) } just Runs
        every { progresos.deleteByLeccionId(1) } just Runs
        every { lecciones.deleteById(1) } just Runs
        servicio.borrar(ADMIN_MM, 1)
        verifyOrder { recetas.deleteById(1); progresos.deleteByLeccionId(1); lecciones.deleteById(1) }
    }

    @Test
    fun leccion_crear_sinYoutube_seGuardaConYoutubeNulo() {
        val guardada = slot<Leccion>()
        every { insumos.findAllById(listOf(1L, 2L)) } returns listOf(insumoDe(1), insumoDe(2))
        every { lecciones.save(capture(guardada)) } answers { guardada.captured.also { it.id = 12 } }
        val dto = servicio.crear(ADMIN_MM, req().copy(youtubeId = null))
        assertNull(guardada.captured.youtubeId)
        assertNull(dto.youtubeId)
    }

    @Test
    fun leccion_crear_clienteNoPuede_da403() {
        assertEquals(403, assertThrows<ApiException> { servicio.crear(CLIENTE_10, req()) }.status.value())
    }
}
