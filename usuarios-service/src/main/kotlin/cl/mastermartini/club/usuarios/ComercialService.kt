package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.CrearComercialRequest
import cl.mastermartini.club.usuarios.dto.UsuarioDto
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service

private fun nuevoComercial(usuarios: UsuarioRepository, encoder: PasswordEncoder, nombre: String, email: String, password: String): Usuario =
    usuarios.save(
        Usuario(negocioId = null, nombre = nombre.trim(), email = normalizarEmail(email), passwordHash = encoder.encode(password), rol = Rol.COMERCIAL)
    )

@Service
class ComercialService(private val usuarios: UsuarioRepository, private val encoder: PasswordEncoder) {
    fun crear(c: Claims, req: CrearComercialRequest): UsuarioDto {
        exigirRol(c, Rol.COMERCIAL)
        if (req.password.length < PASSWORD_MINIMA) throw datosInvalidos("La contraseña debe tener al menos $PASSWORD_MINIMA caracteres.")
        val email = correoValido(req.email)
        if (usuarios.existsByEmail(email)) throw ApiException(HttpStatus.CONFLICT, "EMAIL_DUPLICADO", "Ese correo ya está registrado.")
        return nuevoComercial(usuarios, encoder, req.nombre, email, req.password).aDto()
    }
}

/** Crea el primer COMERCIAL al arrancar con COMERCIAL_EMAIL y COMERCIAL_PASSWORD del .env; nada de esto vive en el repositorio. */
@Component
class ComercialSembrador(
    private val usuarios: UsuarioRepository,
    private val encoder: PasswordEncoder,
    @Value("\${COMERCIAL_EMAIL:}") private val email: String,
    @Value("\${COMERCIAL_PASSWORD:}") private val password: String
) : ApplicationRunner {
    override fun run(args: ApplicationArguments?) {
        if (usuarios.existsByRol(Rol.COMERCIAL)) return
        check(email.isNotBlank() && password.length >= PASSWORD_MINIMA) {
            "Faltan COMERCIAL_EMAIL o COMERCIAL_PASSWORD (mínimo $PASSWORD_MINIMA caracteres) para crear el primer comercial."
        }
        nuevoComercial(usuarios, encoder, "Master Martini", email, password)
    }
}
