package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.repos.InsumoRepository
import cl.mastermartini.club.common.ApiException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.jdbc.core.JdbcTemplate
import java.util.Optional

class InsumoImagenServiceTest {
    private val insumos = mockk<InsumoRepository>()
    private val jdbc = mockk<JdbcTemplate>(relaxed = true)
    private val servicio = InsumoImagenService(insumos, jdbc)
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0)

    @Test
    fun guardar_marcaElInsumoComoSubido() {
        every { insumos.findById(1) } returns Optional.of(insumoDe(1).also { it.imagenMediaId = 336 })
        every { insumos.save(any()) } answers { firstArg() }
        val dto = servicio.guardar(ADMIN_MM, 1, jpeg)
        assertTrue(dto.imagenRecurso!!.startsWith("subida_"))
        assertNull(dto.imagenMediaId)
    }

    @Test
    fun guardar_rechazaSinPermisoNoJpegYPesadas() {
        assertEquals(403, assertThrows<ApiException> { servicio.guardar(CLIENTE_10, 1, jpeg) }.status.value())
        assertEquals(400, assertThrows<ApiException> { servicio.guardar(ADMIN_MM, 1, "hola".toByteArray()) }.status.value())
        assertEquals(400, assertThrows<ApiException> { servicio.guardar(ADMIN_MM, 1, jpeg + ByteArray(1_000_000)) }.status.value())
    }
}
