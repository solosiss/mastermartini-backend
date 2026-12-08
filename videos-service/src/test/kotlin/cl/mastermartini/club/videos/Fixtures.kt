package cl.mastermartini.club.videos

import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import java.nio.ByteBuffer

val ADMIN_MM = Claims(99, Rol.ADMIN, null, true)
val CLIENTE_10 = Claims(3, Rol.CLIENTE, 10, true)

fun caja(tipo: String, cuerpo: ByteArray): ByteArray =
    ByteBuffer.allocate(8 + cuerpo.size).putInt(8 + cuerpo.size).put(tipo.toByteArray()).put(cuerpo).array()

fun mvhd(timescale: Int, duracion: Int): ByteArray =
    caja("mvhd", ByteBuffer.allocate(20).put(0).put(byteArrayOf(0, 0, 0)).putInt(0).putInt(0).putInt(timescale).putInt(duracion).array())

/** MP4 mínimo de 5 s (timescale 1000, duración 5000); con moov al final o al inicio. */
fun mp4(moovAlFinal: Boolean = false, conMoov: Boolean = true): ByteArray {
    val ftyp = caja("ftyp", "isom".toByteArray() + byteArrayOf(0, 0, 0, 0) + "isom".toByteArray())
    val mdat = caja("mdat", ByteArray(100))
    val moov = caja("moov", mvhd(1000, 5000))
    return when {
        !conMoov -> ftyp + mdat
        moovAlFinal -> ftyp + mdat + moov
        else -> ftyp + moov + mdat
    }
}

/** Flujo MPEG-TS (empieza con 0x47), lo que entrega YouTube por HLS: no es un MP4. */
fun transportStream(): ByteArray = ByteArray(376).also { for (i in it.indices step 188) it[i] = 0x47 }
