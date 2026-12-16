package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.NegocioDto
import cl.mastermartini.club.usuarios.dto.UsuarioDto
import cl.mastermartini.club.usuarios.entidades.Negocio
import cl.mastermartini.club.usuarios.entidades.Usuario
import org.springframework.http.HttpStatus

fun Usuario.aDto() = UsuarioDto(id!!, nombre, email, rol, activo)
fun Negocio.aDto() = NegocioDto(id!!, nombre, rut, rubro, direccion, telefono, numEmpleados, verificado, rechazado)

fun exigirRol(c: Claims, rol: Rol) {
    if (c.rol != rol) throw ApiException(HttpStatus.FORBIDDEN, "SIN_PERMISO", "No tienes permiso para esta acción.")
}

fun noEncontrado() = ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", "No existe.")
fun datosInvalidos(mensaje: String) = ApiException(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", mensaje)

private val FORMATO_EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** Normaliza el correo (espacios y mayúsculas del teclado del celular) y exige un formato válido. */
fun correoValido(email: String): String {
    val normal = normalizarEmail(email)
    if (!FORMATO_EMAIL.matches(normal)) throw datosInvalidos("Ingresa un correo válido.")
    return normal
}
