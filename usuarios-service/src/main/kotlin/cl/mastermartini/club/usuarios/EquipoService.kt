package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.ActualizarMiembroRequest
import cl.mastermartini.club.usuarios.dto.CrearMiembroRequest
import cl.mastermartini.club.usuarios.dto.UsuarioDto
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

private val ROLES_DEL_EQUIPO = setOf(Rol.ENCARGADO, Rol.EMPLEADO)

@Service
class EquipoService(private val usuarios: UsuarioRepository, private val encoder: PasswordEncoder) {

    fun listar(c: Claims): List<UsuarioDto> {
        exigirRol(c, Rol.ADMIN)
        return usuarios.findByNegocioIdAndActivoTrue(c.negocioId!!).map { it.aDto() }
    }

    fun crear(c: Claims, req: CrearMiembroRequest): UsuarioDto {
        exigirRol(c, Rol.ADMIN)
        if (req.rol !in ROLES_DEL_EQUIPO) throw datosInvalidos("Solo puedes crear encargados o empleados.")
        if (req.password.length < PASSWORD_MINIMA) throw datosInvalidos("La contraseña debe tener al menos $PASSWORD_MINIMA caracteres.")
        val email = correoValido(req.email)
        if (usuarios.existsByEmail(email)) throw ApiException(HttpStatus.CONFLICT, "EMAIL_DUPLICADO", "Ese correo ya está registrado.")
        return usuarios.save(
            Usuario(negocioId = c.negocioId, nombre = req.nombre.trim(), email = email, passwordHash = encoder.encode(req.password), rol = req.rol)
        ).aDto()
    }

    fun actualizar(c: Claims, id: Long, req: ActualizarMiembroRequest): UsuarioDto {
        val u = miembro(c, id)
        req.rol?.let {
            if (it !in ROLES_DEL_EQUIPO) throw datosInvalidos("Solo puedes asignar encargado o empleado.")
            u.rol = it
        }
        req.nombre?.takeIf { it.isNotBlank() }?.let { u.nombre = it.trim() }
        return usuarios.save(u).aDto()
    }

    fun borrar(c: Claims, id: Long) {
        val u = miembro(c, id)
        u.activo = false
        usuarios.save(u)
    }

    /** Un miembro activo del negocio del ADMIN; nunca un ADMIN (ni él mismo), así el negocio no queda sin administrador. */
    private fun miembro(c: Claims, id: Long): Usuario {
        exigirRol(c, Rol.ADMIN)
        val u = usuarios.findById(id).orElse(null)
        if (u == null || u.negocioId != c.negocioId || !u.activo) throw noEncontrado()
        if (u.rol == Rol.ADMIN) throw datosInvalidos("No se puede modificar ni borrar a un administrador.")
        return u
    }
}
