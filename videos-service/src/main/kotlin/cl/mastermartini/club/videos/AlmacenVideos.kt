package cl.mastermartini.club.videos

import cl.mastermartini.club.common.ApiException
import org.springframework.http.HttpStatus
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

data class ArchivoGuardado(val nombre: String, val bytes: Long)

interface AlmacenVideos {
    /** Guarda en streaming con un nombre generado por el servidor (UUID + extensión); nunca el que manda el cliente. */
    fun guardar(entrada: InputStream, declarado: Long?, extension: String): ArchivoGuardado
    fun ruta(nombre: String): Path
    fun borrar(nombre: String)
}

/**
 * Archivos en una carpeta (volumen Docker). Único freno: que quede libre al menos [reservaBytes] de disco,
 * para que un video enorme no tumbe MySQL ni los otros servicios que comparten la instancia.
 */
class AlmacenEnDisco(
    private val carpeta: Path,
    private val reservaBytes: Long,
    private val espacioLibre: (Path) -> Long = { Files.getFileStore(it).usableSpace }
) : AlmacenVideos {
    private val patron = Regex("^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(mp4|img)$")

    init { Files.createDirectories(carpeta) }

    override fun guardar(entrada: InputStream, declarado: Long?, extension: String): ArchivoGuardado {
        if (declarado != null && espacioLibre(carpeta) - declarado < reservaBytes) throw sinEspacio()
        val nombre = UUID.randomUUID().toString() + extension
        require(patron.matches(nombre)) { "extensión no permitida" }
        val temporal = carpeta.resolve(".tmp-$nombre")
        try {
            var total = 0L
            Files.newOutputStream(temporal).use { salida ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = entrada.read(buffer)
                    if (n < 0) break
                    total += n
                    if (espacioLibre(carpeta) - total < reservaBytes) throw sinEspacio()
                    salida.write(buffer, 0, n)
                }
            }
            Files.move(temporal, carpeta.resolve(nombre), StandardCopyOption.ATOMIC_MOVE)
            return ArchivoGuardado(nombre, total)
        } catch (e: Exception) {
            Files.deleteIfExists(temporal)
            throw e
        }
    }

    override fun ruta(nombre: String): Path {
        if (!patron.matches(nombre)) throw ApiException(HttpStatus.BAD_REQUEST, "ARCHIVO_INVALIDO", "Nombre de archivo no válido.")
        return carpeta.resolve(nombre)
    }

    override fun borrar(nombre: String) {
        Files.deleteIfExists(ruta(nombre))
    }

    private fun sinEspacio() = ApiException(
        HttpStatus.INSUFFICIENT_STORAGE, "SIN_ESPACIO", "No hay espacio suficiente en el servidor para guardar este video."
    )
}
