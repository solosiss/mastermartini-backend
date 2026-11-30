package cl.mastermartini.club.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class JwtServiceTest {
    private val secret = "una-clave-de-prueba-de-al-menos-32-bytes!!"
    private val t0 = Instant.parse("2026-11-21T12:00:00Z")
    private fun servicio(ahora: Instant = t0, clave: String = secret) =
        JwtService(clave, Duration.ofHours(4), Clock.fixed(ahora, ZoneOffset.UTC))

    @Test
    fun emitirYValidar_devuelveLosMismosClaims() {
        val claims = Claims(7L, Rol.ADMIN, 3L, true)
        assertEquals(claims, servicio().validar(servicio().emitir(claims)))
    }

    @Test
    fun negocioIdNulo_sePreserva() {
        val claims = Claims(1L, Rol.COMERCIAL, null, false)
        assertEquals(claims, servicio().validar(servicio().emitir(claims)))
    }

    @Test
    fun tokenAlterado_devuelveNull() {
        val token = servicio().emitir(Claims(7L, Rol.ADMIN, 3L, true))
        assertNull(servicio().validar(token.dropLast(3) + "abc"))
        assertNull(servicio().validar("no.es.un.token"))
    }

    @Test
    fun tokenVencido_devuelveNull() {
        val token = servicio().emitir(Claims(7L, Rol.ADMIN, 3L, true))
        assertNull(servicio(ahora = t0.plusSeconds(4 * 3600 + 1)).validar(token))
    }

    @Test
    fun tokenFirmadoConOtraClave_devuelveNull() {
        val token = servicio(clave = "otra-clave-distinta-de-al-menos-32-bytes!!").emitir(Claims(7L, Rol.ADMIN, 3L, true))
        assertNull(servicio().validar(token))
    }

    @Test
    fun secretoCorto_lanzaIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) { JwtService("corta") }
    }
}
