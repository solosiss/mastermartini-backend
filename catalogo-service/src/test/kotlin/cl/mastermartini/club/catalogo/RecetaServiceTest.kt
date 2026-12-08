package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.RecetaRequest
import cl.mastermartini.club.catalogo.entidades.Receta
import cl.mastermartini.club.catalogo.repos.LeccionRepository
import cl.mastermartini.club.catalogo.repos.RecetaRepository
import cl.mastermartini.club.common.ApiException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RecetaServiceTest {
    private val lecciones = mockk<LeccionRepository>()
    private val recetas = mockk<RecetaRepository>()
    private val servicio = RecetaService(lecciones, recetas)

    private fun codigo(c: cl.mastermartini.club.common.Claims = ADMIN_MM, req: RecetaRequest, id: Long = 1) =
        assertThrows<ApiException> { servicio.guardar(c, id, req) }.status.value()

    @Test
    fun receta_sinIngredientesOSinPasos_seRechaza() {
        every { lecciones.existsById(1) } returns true
        assertEquals(400, codigo(req = RecetaRequest(emptyList(), listOf("Batir"))))
        assertEquals(400, codigo(req = RecetaRequest(listOf("Huevo"), emptyList())))
        assertEquals(400, codigo(req = RecetaRequest(listOf("  "), listOf("Batir"))))
        verify(exactly = 0) { recetas.save(any()) }
    }

    @Test
    fun receta_porNoComercial_da403() {
        assertEquals(403, codigo(c = CLIENTE_10, req = RecetaRequest(listOf("Huevo"), listOf("Batir"))))
    }

    @Test
    fun receta_leccionInexistente_da404() {
        every { lecciones.existsById(5) } returns false
        assertEquals(404, codigo(req = RecetaRequest(listOf("Huevo"), listOf("Batir")), id = 5))
    }

    @Test
    fun receta_reemplazaLaAnterior_yRecortaEspacios() {
        val guardada = slot<Receta>()
        every { lecciones.existsById(1) } returns true
        every { recetas.save(capture(guardada)) } answers { guardada.captured }
        val dto = servicio.guardar(ADMIN_MM, 1, RecetaRequest(listOf(" 2 huevos ", "100 g de harina"), listOf("Batir ", "Hornear")))
        assertEquals(1L, guardada.captured.leccionId)
        assertEquals(listOf("2 huevos", "100 g de harina"), guardada.captured.ingredientes)
        assertEquals(listOf("Batir", "Hornear"), dto.pasos)
    }
}
