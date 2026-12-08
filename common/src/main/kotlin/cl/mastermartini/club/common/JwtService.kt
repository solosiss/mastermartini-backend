package cl.mastermartini.club.common

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import java.time.Clock
import java.time.Duration
import java.util.Date
import javax.crypto.SecretKey

/** Marca del esquema de roles actual. Los tokens emitidos antes del cambio a ADMIN/CLIENTE no la llevan y se rechazan. */
private const val ESQUEMA = 2

class JwtService(
    secret: String,
    private val ttl: Duration = Duration.ofHours(4),
    private val clock: Clock = Clock.systemUTC()
) {
    private val key: SecretKey

    init {
        val bytes = secret.toByteArray(Charsets.UTF_8)
        require(bytes.size >= 32) { "JWT_SECRET debe tener al menos 32 bytes" }
        key = Keys.hmacShaKeyFor(bytes)
    }

    fun emitir(claims: Claims): String {
        val ahora = clock.instant()
        return Jwts.builder()
            .subject(claims.usuarioId.toString())
            .claim("esq", ESQUEMA)
            .claim("rol", claims.rol.name)
            .claim("negocioId", claims.negocioId)
            .claim("verificado", claims.verificado)
            .issuedAt(Date.from(ahora))
            .expiration(Date.from(ahora.plus(ttl)))
            .signWith(key)
            .compact()
    }

    /** null si la firma, el formato o el vencimiento fallan. */
    fun validar(token: String): Claims? = try {
        val p = Jwts.parser().verifyWith(key).clock { Date.from(clock.instant()) }.build()
            .parseSignedClaims(token).payload
        if ((p["esq"] as? Number)?.toInt() != ESQUEMA) null
        else Claims(
            usuarioId = p.subject.toLong(),
            rol = Rol.valueOf(p["rol"] as String),
            negocioId = (p["negocioId"] as Number?)?.toLong(),
            verificado = p["verificado"] as Boolean
        )
    } catch (e: Exception) {
        null
    }
}
