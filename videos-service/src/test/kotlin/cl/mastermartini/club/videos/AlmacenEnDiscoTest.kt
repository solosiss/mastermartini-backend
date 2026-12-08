package cl.mastermartini.club.videos

import cl.mastermartini.club.common.ApiException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path

class AlmacenEnDiscoTest {
    @TempDir lateinit var dir: Path

    private fun almacen(libre: Long = Long.MAX_VALUE, reserva: Long = 0) = AlmacenEnDisco(dir, reserva) { libre }
    private fun archivos() = Files.list(dir).use { it.toList() }

    @Test
    fun guarda_con_nombre_uuid_y_devuelve_los_bytes() {
        val r = almacen().guardar(ByteArrayInputStream(ByteArray(5000)), 5000, ".mp4")
        assertTrue(Regex("^[0-9a-f-]{36}\\.mp4$").matches(r.nombre)) { r.nombre }
        assertEquals(5000L, r.bytes)
        assertEquals(5000L, Files.size(dir.resolve(r.nombre)))
        assertEquals(1, archivos().size)
    }

    @Test
    fun ruta_nunca_sale_de_la_carpeta() {
        listOf("../x.mp4", "a/b.mp4", "..", "", "x.sh", "/etc/passwd").forEach {
            assertThrows<ApiException>(it) { almacen().ruta(it) }
        }
    }

    @Test
    fun ruta_de_un_nombre_generado_queda_dentro() {
        val r = almacen().guardar(ByteArrayInputStream(ByteArray(10)), 10, ".mp4")
        assertTrue(almacen().ruta(r.nombre).startsWith(dir))
    }

    @Test
    fun limpia_el_temporal_si_el_flujo_se_corta() {
        val roto = object : InputStream() {
            var n = 0
            override fun read(): Int = if (n++ < 100) 1 else throw IOException("se cortó la conexión")
        }
        assertThrows<IOException> { almacen().guardar(roto, null, ".mp4") }
        assertTrue(archivos().isEmpty()) { archivos().toString() }
    }

    @Test
    fun da_507_si_lo_declarado_no_deja_la_reserva() {
        val e = assertThrows<ApiException> { almacen(libre = 1000, reserva = 500).guardar(ByteArrayInputStream(ByteArray(600)), 600, ".mp4") }
        assertEquals(507, e.status.value())
        assertEquals("SIN_ESPACIO", e.codigo)
        assertTrue(archivos().isEmpty())
    }

    @Test
    fun da_507_mientras_escribe_y_no_deja_medio_archivo() {
        val e = assertThrows<ApiException> { almacen(libre = 1_000_000).guardar(ByteArrayInputStream(ByteArray(3_000_000)), null, ".mp4") }
        assertEquals(507, e.status.value())
        assertTrue(archivos().isEmpty())
    }

    @Test
    fun borrar_elimina_el_archivo_y_no_falla_si_no_existe() {
        val a = almacen()
        val r = a.guardar(ByteArrayInputStream(ByteArray(10)), 10, ".mp4")
        a.borrar(r.nombre)
        assertFalse(Files.exists(dir.resolve(r.nombre)))
        a.borrar(r.nombre)
    }
}
