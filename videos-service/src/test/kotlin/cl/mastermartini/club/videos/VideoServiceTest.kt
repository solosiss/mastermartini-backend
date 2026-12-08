package cl.mastermartini.club.videos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.videos.entidades.Video
import cl.mastermartini.club.videos.repos.VideoRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.springframework.mock.web.MockMultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class VideoServiceTest {
    @TempDir lateinit var dir: Path
    private val repo = mockk<VideoRepository>(relaxed = true)
    private val reloj = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC)
    private fun servicio() = VideoService(repo, AlmacenEnDisco(dir, 0) { Long.MAX_VALUE }, reloj)
    private fun archivos() = Files.list(dir).use { it.toList() }
    private fun video(bytes: ByteArray = mp4()) = MockMultipartFile("video", "mio.mp4", "video/mp4", bytes)
    private fun miniatura(bytes: ByteArray = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2)) =
        MockMultipartFile("miniatura", "m.jpg", "image/jpeg", bytes)

    @Test
    fun solo_admin_sube() {
        assertEquals(403, assertThrows<ApiException> { servicio().subir(CLIENTE_10, 1, video(), null) }.status.value())
        assertTrue(archivos().isEmpty())
        verify(exactly = 0) { repo.save(any()) }
    }

    @Test
    fun da_409_si_la_leccion_ya_tiene_video_y_no_escribe_nada() {
        every { repo.existsByLeccionId(1) } returns true
        assertEquals(409, assertThrows<ApiException> { servicio().subir(ADMIN_MM, 1, video(), null) }.status.value())
        assertTrue(archivos().isEmpty())
    }

    @Test
    fun rechaza_si_no_es_mp4_con_415_sin_escribir() {
        val e = assertThrows<ApiException> { servicio().subir(ADMIN_MM, 1, video(transportStream()), null) }
        assertEquals(415, e.status.value())
        assertTrue(archivos().isEmpty())
    }

    @Test
    fun rechaza_miniatura_invalida_y_borra_el_video_ya_guardado() {
        val e = assertThrows<ApiException> { servicio().subir(ADMIN_MM, 1, video(), miniatura("no soy imagen".toByteArray())) }
        assertEquals(415, e.status.value())
        assertTrue(archivos().isEmpty())
        verify(exactly = 0) { repo.save(any()) }
    }

    @Test
    fun sube_guarda_los_archivos_y_la_fila_con_duracion() {
        every { repo.existsByLeccionId(1) } returns false
        val fila = slot<Video>()
        every { repo.save(capture(fila)) } answers { fila.captured.also { it.id = 5 } }
        val dto = servicio().subir(ADMIN_MM, 1, video(), miniatura())
        assertEquals(1L, fila.captured.leccionId)
        assertEquals(5, fila.captured.duracionSeg)
        assertEquals(99L, fila.captured.subidoPor)
        assertEquals("video/mp4", fila.captured.tipo)
        assertEquals(Instant.parse("2026-12-07T12:00:00Z"), fila.captured.creadoEn)
        assertEquals(mp4().size.toLong(), fila.captured.tamanoBytes)
        assertEquals(2, archivos().size)
        assertEquals(1L, dto.leccionId); assertEquals(5, dto.duracionSeg); assertTrue(dto.tieneMiniatura)
    }

    @Test
    fun sin_miniatura_la_fila_no_la_declara() {
        val fila = slot<Video>()
        every { repo.save(capture(fila)) } answers { fila.captured.also { it.id = 5 } }
        val dto = servicio().subir(ADMIN_MM, 2, video(), null)
        assertNull(fila.captured.miniatura); assertFalse(dto.tieneMiniatura)
    }

    @Test
    fun no_deja_archivos_si_falla_el_guardado_de_la_fila() {
        every { repo.save(any()) } throws IllegalStateException("BD caída")
        assertThrows<IllegalStateException> { servicio().subir(ADMIN_MM, 1, video(), miniatura()) }
        assertTrue(archivos().isEmpty())
    }

    @Test
    fun lista_con_duracion_y_miniatura() {
        every { repo.findAllByOrderByLeccionId() } returns listOf(
            Video(id = 1, leccionId = 3, archivo = "a.mp4", miniatura = "b.img", duracionSeg = 61, tamanoBytes = 1, tipo = "video/mp4", subidoPor = 99, creadoEn = Instant.EPOCH),
            Video(id = 2, leccionId = 4, archivo = "c.mp4", miniatura = null, duracionSeg = null, tamanoBytes = 1, tipo = "video/mp4", subidoPor = 99, creadoEn = Instant.EPOCH)
        )
        val l = servicio().listar()
        assertEquals(listOf(3L, 4L), l.map { it.leccionId }); assertEquals(61, l[0].duracionSeg); assertNull(l[1].duracionSeg)
        assertTrue(l[0].tieneMiniatura); assertFalse(l[1].tieneMiniatura)
    }

    @Test
    fun archivo_y_miniatura_dan_404_si_no_existen() {
        every { repo.findByLeccionId(9) } returns null
        assertEquals(404, assertThrows<ApiException> { servicio().archivo(9) }.status.value())
        assertEquals(404, assertThrows<ApiException> { servicio().miniatura(9) }.status.value())
        every { repo.findByLeccionId(8) } returns Video(id = 1, leccionId = 8, archivo = "a.mp4", miniatura = null, duracionSeg = 1, tamanoBytes = 1, tipo = "video/mp4", subidoPor = 99, creadoEn = Instant.EPOCH)
        assertEquals(404, assertThrows<ApiException> { servicio().miniatura(8) }.status.value())
    }

    @Test
    fun borrar_solo_admin_quita_fila_y_archivos() {
        every { repo.existsByLeccionId(1) } returns false
        val fila = slot<Video>()
        every { repo.save(capture(fila)) } answers { fila.captured.also { it.id = 5 } }
        servicio().subir(ADMIN_MM, 1, video(), miniatura())
        every { repo.findByLeccionId(1) } returns fila.captured
        assertEquals(403, assertThrows<ApiException> { servicio().borrar(CLIENTE_10, 1) }.status.value())
        assertEquals(2, archivos().size)
        servicio().borrar(ADMIN_MM, 1)
        assertTrue(archivos().isEmpty())
        verify { repo.delete(fila.captured) }
    }

    @Test
    fun borrar_inexistente_da_404() {
        every { repo.findByLeccionId(7) } returns null
        assertEquals(404, assertThrows<ApiException> { servicio().borrar(ADMIN_MM, 7) }.status.value())
    }
}
