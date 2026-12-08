package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

/** Crea el ADMIN (Master Martini) al arrancar con ADMIN_EMAIL y ADMIN_PASSWORD del .env; nada de esto vive en el repositorio. */
@Component
class AdminSembrador(
    private val usuarios: UsuarioRepository,
    private val encoder: PasswordEncoder,
    @Value("\${ADMIN_EMAIL:}") private val email: String,
    @Value("\${ADMIN_PASSWORD:}") private val password: String
) : ApplicationRunner {
    override fun run(args: ApplicationArguments?) {
        if (usuarios.existsByRol(Rol.ADMIN)) return
        check(email.isNotBlank() && password.length >= PASSWORD_MINIMA) {
            "Faltan ADMIN_EMAIL o ADMIN_PASSWORD (mínimo $PASSWORD_MINIMA caracteres) para crear el administrador."
        }
        usuarios.save(
            Usuario(negocioId = null, nombre = "Master Martini", email = normalizarEmail(email), passwordHash = encoder.encode(password), rol = Rol.ADMIN)
        )
    }
}
