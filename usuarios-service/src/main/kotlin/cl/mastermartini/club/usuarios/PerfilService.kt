package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.ActualizarPerfilRequest
import cl.mastermartini.club.usuarios.dto.PerfilDto
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service

@Service
class PerfilService(private val usuarios: UsuarioRepository, private val negocios: NegocioRepository) {

    fun obtener(c: Claims): PerfilDto {
        val u = usuarios.findById(c.usuarioId).orElseThrow { noEncontrado() }
        val negocio = u.negocioId?.let { negocios.findById(it).orElse(null) }
        return PerfilDto(u.id!!, u.nombre, u.email, u.rol, u.lecturaAumentada, negocio?.aDto())
    }

    fun actualizar(c: Claims, req: ActualizarPerfilRequest): PerfilDto {
        val u = usuarios.findById(c.usuarioId).orElseThrow { noEncontrado() }
        val tocaElNegocio = req.direccion != null || req.telefono != null || req.numEmpleados != null
        if (tocaElNegocio) {
            if (u.rol != Rol.ADMIN) throw ApiException(HttpStatus.FORBIDDEN, "SIN_PERMISO", "Solo el administrador edita los datos del negocio.")
            if ((req.numEmpleados ?: 1) < 1) throw datosInvalidos("Indica cuántas personas trabajan en tu negocio.")
            val n = negocios.findById(u.negocioId!!).orElseThrow { noEncontrado() }
            req.direccion?.takeIf { it.isNotBlank() }?.let { n.direccion = it.trim() }
            req.telefono?.takeIf { it.isNotBlank() }?.let { n.telefono = it.trim() }
            req.numEmpleados?.let { n.numEmpleados = it }
            negocios.save(n)
        }
        req.nombre?.takeIf { it.isNotBlank() }?.let { u.nombre = it.trim() }
        req.lecturaAumentada?.let { u.lecturaAumentada = it }
        usuarios.save(u)
        return obtener(c)
    }
}
