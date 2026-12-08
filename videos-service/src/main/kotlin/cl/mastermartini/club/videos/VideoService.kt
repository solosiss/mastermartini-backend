package cl.mastermartini.club.videos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.videos.dto.VideoDto
import cl.mastermartini.club.videos.entidades.Video
import cl.mastermartini.club.videos.repos.VideoRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.io.BufferedInputStream
import java.nio.file.Path
import java.time.Clock

private fun sinPermiso() = ApiException(HttpStatus.FORBIDDEN, "SIN_PERMISO", "No tienes permiso para esta acción.")
private fun noEncontrado() = ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", "No existe.")

@Service
class VideoService(private val videos: VideoRepository, private val almacen: AlmacenVideos, private val clock: Clock) {

    fun subir(c: Claims, leccionId: Long, video: MultipartFile, miniatura: MultipartFile?): VideoDto {
        if (c.rol != Rol.ADMIN) throw sinPermiso()
        if (videos.existsByLeccionId(leccionId)) {
            throw ApiException(HttpStatus.CONFLICT, "VIDEO_YA_EXISTE", "Esa lección ya tiene un video.")
        }
        val guardado = guardarValidado(video, ".mp4", LectorMp4::esMp4, "NO_ES_MP4", "El video debe ser un archivo MP4.")
        var archivoMiniatura: ArchivoGuardado? = null
        try {
            if (miniatura != null && !miniatura.isEmpty) {
                archivoMiniatura = guardarValidado(miniatura, ".img", LectorMp4::esImagen, "NO_ES_IMAGEN", "La miniatura debe ser JPEG o PNG.")
            }
            val fila = videos.save(
                Video(
                    leccionId = leccionId, archivo = guardado.nombre, miniatura = archivoMiniatura?.nombre,
                    duracionSeg = LectorMp4.duracionSeg(almacen.ruta(guardado.nombre)), tamanoBytes = guardado.bytes,
                    tipo = "video/mp4", subidoPor = c.usuarioId, creadoEn = clock.instant()
                )
            )
            return fila.aDto()
        } catch (e: Exception) {
            almacen.borrar(guardado.nombre)
            archivoMiniatura?.let { almacen.borrar(it.nombre) }
            throw e
        }
    }

    fun listar(): List<VideoDto> = videos.findAllByOrderByLeccionId().map { it.aDto() }

    fun archivo(leccionId: Long): Path = almacen.ruta((videos.findByLeccionId(leccionId) ?: throw noEncontrado()).archivo)

    fun miniatura(leccionId: Long): Path {
        val nombre = (videos.findByLeccionId(leccionId) ?: throw noEncontrado()).miniatura ?: throw noEncontrado()
        return almacen.ruta(nombre)
    }

    fun borrar(c: Claims, leccionId: Long) {
        if (c.rol != Rol.ADMIN) throw sinPermiso()
        val fila = videos.findByLeccionId(leccionId) ?: throw noEncontrado()
        videos.delete(fila)
        almacen.borrar(fila.archivo)
        fila.miniatura?.let { almacen.borrar(it) }
    }

    /** Mira los primeros bytes antes de escribir nada: un archivo que no sirve se rechaza sin tocar el disco. */
    private fun guardarValidado(
        archivo: MultipartFile, extension: String, valido: (ByteArray) -> Boolean, codigo: String, mensaje: String
    ): ArchivoGuardado {
        BufferedInputStream(archivo.inputStream).use { entrada ->
            entrada.mark(16)
            val cabecera = entrada.readNBytes(16)
            entrada.reset()
            if (!valido(cabecera)) throw ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, codigo, mensaje)
            return almacen.guardar(entrada, archivo.size, extension)
        }
    }

    private fun Video.aDto() = VideoDto(leccionId, duracionSeg, miniatura != null)
}
