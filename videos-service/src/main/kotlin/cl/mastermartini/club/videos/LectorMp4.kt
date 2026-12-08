package cl.mastermartini.club.videos

import java.io.RandomAccessFile
import java.nio.file.Path

/** Lee lo mínimo de un MP4 sin depender de ffmpeg: la firma y la duración del átomo mvhd. */
object LectorMp4 {
    /** Un MP4 real trae "ftyp" en los bytes 4 a 8; un flujo MPEG-TS (HLS de YouTube) empieza con 0x47. */
    fun esMp4(cabecera: ByteArray): Boolean =
        cabecera.size >= 12 && String(cabecera, 4, 4, Charsets.ISO_8859_1) == "ftyp"

    fun esImagen(cabecera: ByteArray): Boolean {
        val jpeg = cabecera.size >= 3 && cabecera[0] == 0xFF.toByte() && cabecera[1] == 0xD8.toByte() && cabecera[2] == 0xFF.toByte()
        val png = cabecera.size >= 4 && cabecera[0] == 0x89.toByte() && cabecera[1] == 0x50.toByte() && cabecera[2] == 0x4E.toByte() && cabecera[3] == 0x47.toByte()
        return jpeg || png
    }

    /** Segundos de duración, o null si no se puede leer (archivo raro o truncado). El video se acepta igual. */
    fun duracionSeg(archivo: Path): Int? = try {
        RandomAccessFile(archivo.toFile(), "r").use { f -> buscarMvhd(f, 0, f.length()) }
    } catch (e: Exception) {
        null
    }

    private fun buscarMvhd(f: RandomAccessFile, desde: Long, hasta: Long): Int? {
        var pos = desde
        while (pos + 8 <= hasta) {
            f.seek(pos)
            var tam = f.readInt().toLong() and 0xFFFFFFFFL
            val tipo = ByteArray(4).also { f.readFully(it) }.toString(Charsets.ISO_8859_1)
            var cabecera = 8L
            if (tam == 1L) { tam = f.readLong(); cabecera = 16 } else if (tam == 0L) tam = hasta - pos
            if (tam < cabecera || pos + tam > hasta) return null
            when (tipo) {
                "moov" -> return buscarMvhd(f, pos + cabecera, pos + tam)
                "mvhd" -> return leerMvhd(f)
            }
            pos += tam
        }
        return null
    }

    private fun leerMvhd(f: RandomAccessFile): Int? {
        val version = f.readUnsignedByte()
        f.skipBytes(3)
        val timescale: Long
        val duracion: Long
        if (version == 1) { f.skipBytes(16); timescale = f.readInt().toLong() and 0xFFFFFFFFL; duracion = f.readLong() }
        else { f.skipBytes(8); timescale = f.readInt().toLong() and 0xFFFFFFFFL; duracion = f.readInt().toLong() and 0xFFFFFFFFL }
        if (timescale == 0L) return null
        return Math.round(duracion.toDouble() / timescale).toInt()
    }
}
