package cl.mastermartini.club.videos

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeBytes

class LectorMp4Test {
    @TempDir lateinit var dir: Path

    private fun archivo(bytes: ByteArray): Path = dir.resolve("v.mp4").also { it.writeBytes(bytes) }

    @Test fun reconoce_ftyp() = assertTrue(LectorMp4.esMp4(mp4()))

    @Test fun rechaza_ts_texto_y_cabecera_corta() {
        assertFalse(LectorMp4.esMp4(transportStream()))
        assertFalse(LectorMp4.esMp4("hola mundo!!".toByteArray()))
        assertFalse(LectorMp4.esMp4(byteArrayOf(1, 2, 3)))
    }

    @Test fun esImagen_jpeg_png_y_nada_mas() {
        assertTrue(LectorMp4.esImagen(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertTrue(LectorMp4.esImagen(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)))
        assertFalse(LectorMp4.esImagen("GIF89a".toByteArray()))
    }

    @Test fun lee_duracion_con_moov_al_inicio() = assertEquals(5, LectorMp4.duracionSeg(archivo(mp4(moovAlFinal = false))))

    @Test fun lee_duracion_con_moov_al_final() = assertEquals(5, LectorMp4.duracionSeg(archivo(mp4(moovAlFinal = true))))

    @Test fun duracion_nula_si_no_hay_mvhd() = assertNull(LectorMp4.duracionSeg(archivo(mp4(conMoov = false))))

    @Test fun duracion_nula_si_el_archivo_esta_truncado() {
        val completo = mp4(moovAlFinal = true)
        assertNull(LectorMp4.duracionSeg(archivo(completo.copyOf(completo.size - 10))))
    }

    @Test fun duracion_nula_si_timescale_es_cero() = assertNull(LectorMp4.duracionSeg(archivo(
        caja("ftyp", "isom".toByteArray() + byteArrayOf(0, 0, 0, 0)) + caja("moov", mvhd(0, 5000))
    )))
}
