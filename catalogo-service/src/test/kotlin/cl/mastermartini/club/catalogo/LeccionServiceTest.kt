package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.entidades.Receta
import cl.mastermartini.club.catalogo.repos.LeccionRepository
import cl.mastermartini.club.catalogo.repos.RecetaRepository
import cl.mastermartini.club.common.ApiException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class LeccionServiceTest {
    private val lecciones = mockk<LeccionRepository>()
    private val recetas = mockk<RecetaRepository>()
    private val servicio = LeccionService(lecciones, recetas)

    @Test
    fun leccion_incluyeSusInsumos() {
        every { lecciones.findById(1) } returns Optional.of(leccionDe(1, insumoDe(1), insumoDe(2)))
        every { recetas.findById(1) } returns Optional.empty()
        val dto = servicio.obtener(1)
        assertEquals(setOf(1L, 2L), dto.insumos.map { it.id }.toSet())
        assertEquals(listOf("PANADERIA_PASTELERIA", "RETAIL"), dto.recomendadoPara)
        assertEquals("yt1", dto.youtubeId)
    }

    @Test
    fun leccion_sinReceta_devuelveRecetaNula() {
        every { lecciones.findById(1) } returns Optional.of(leccionDe(1))
        every { recetas.findById(1) } returns Optional.empty()
        val dto = servicio.obtener(1)
        assertNull(dto.receta)
        assertFalse(dto.tieneReceta)
    }

    @Test
    fun leccion_conReceta_laDevuelveEnElDetalle() {
        every { lecciones.findById(1) } returns Optional.of(leccionDe(1))
        every { recetas.findById(1) } returns Optional.of(Receta(leccionId = 1, ingredientes = mutableListOf("2 huevos"), pasos = mutableListOf("Batir")))
        val dto = servicio.obtener(1)
        assertEquals(listOf("2 huevos"), dto.receta!!.ingredientes)
        assertEquals(listOf("Batir"), dto.receta!!.pasos)
        assertTrue(dto.tieneReceta)
    }

    @Test
    fun lecciones_laListaIndicaSiTieneReceta_sinTraerlaCompleta() {
        every { lecciones.findAll() } returns listOf(leccionDe(1), leccionDe(2))
        every { recetas.existsById(1) } returns true
        every { recetas.existsById(2) } returns false
        val lista = servicio.listar()
        assertEquals(listOf(true, false), lista.map { it.tieneReceta })
        assertTrue(lista.all { it.receta == null })
    }

    @Test
    fun leccion_inexistente_da404() {
        every { lecciones.findById(77) } returns Optional.empty()
        assertEquals(404, assertThrows<ApiException> { servicio.obtener(77) }.status.value())
    }
}
