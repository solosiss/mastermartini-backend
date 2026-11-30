package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.ProgresoRequest
import cl.mastermartini.club.catalogo.entidades.Progreso
import cl.mastermartini.club.catalogo.repos.LeccionRepository
import cl.mastermartini.club.catalogo.repos.ProgresoRepository
import cl.mastermartini.club.common.ApiException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ProgresoServiceTest {
    private val progresos = mockk<ProgresoRepository>()
    private val lecciones = mockk<LeccionRepository>()
    private val servicio = ProgresoService(progresos, lecciones)

    @Test
    fun progreso_esPrivadoPorUsuario() {
        every { progresos.findByUsuarioId(3) } returns listOf(Progreso(id = 1, usuarioId = 3, leccionId = 5, guardada = true))
        val lista = servicio.listar(EMPLEADO_10)
        assertEquals(listOf(5L), lista.map { it.leccionId })
        verify(exactly = 0) { progresos.findByUsuarioId(neq(3)) }
    }

    @Test
    fun progreso_actualizar_creaLaFilaYGuarda() {
        val guardado = slot<Progreso>()
        every { lecciones.existsById(5) } returns true
        every { progresos.findByUsuarioIdAndLeccionId(3, 5) } returns null
        every { progresos.save(capture(guardado)) } answers { guardado.captured }
        val dto = servicio.actualizar(EMPLEADO_10, 5, ProgresoRequest(guardada = true, completada = null))
        assertEquals(3L, guardado.captured.usuarioId)
        assertTrue(dto.guardada)
        assertEquals(false, dto.completada)
    }

    @Test
    fun progreso_actualizar_soloCambiaLoQueSeEnvia() {
        val p = Progreso(id = 1, usuarioId = 3, leccionId = 5, guardada = true, completada = false)
        every { lecciones.existsById(5) } returns true
        every { progresos.findByUsuarioIdAndLeccionId(3, 5) } returns p
        every { progresos.save(any()) } answers { firstArg() }
        servicio.actualizar(EMPLEADO_10, 5, ProgresoRequest(guardada = null, completada = true))
        assertTrue(p.guardada)
        assertTrue(p.completada)
    }

    @Test
    fun progreso_leccionInexistente_da404() {
        every { lecciones.existsById(77) } returns false
        assertEquals(404, assertThrows<ApiException> { servicio.actualizar(EMPLEADO_10, 77, ProgresoRequest(true, null)) }.status.value())
    }
}
