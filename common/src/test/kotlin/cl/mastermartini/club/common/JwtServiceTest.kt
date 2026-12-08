package cl.mastermartini.club.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.junit.jupiter.api.Test
import java.util.Date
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
        val claims = Claims(1L, Rol.CLIENTE, null, false)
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

    // Token como los que emitía la versión anterior: firmado con la clave actual pero sin la marca de esquema.
    private fun tokenAntiguo(rol: String): String = Jwts.builder()
        .subject("7").claim("rol", rol).claim("negocioId", 3L).claim("verificado", true)
        .issuedAt(Date.from(t0)).expiration(Date.from(t0.plusSeconds(3600)))
        .signWith(Keys.hmacShaKeyFor(secret.toByteArray())).compact()

    @Test
    fun tokenAntiguoSinMarcaDeEsquema_devuelveNull_aunqueElRolExista() {
        // Un dueño con sesión vieja llevaba rol ADMIN; ahora ADMIN es Master Martini.
        assertNull(servicio().validar(tokenAntiguo("ADMIN")))
    }

    @Test
    fun tokenConRolEliminado_devuelveNull() {
        assertNull(servicio().validar(tokenAntiguo("COMERCIAL")))
        assertNull(servicio().validar(tokenAntiguo("EMPLEADO")))
    }
}
