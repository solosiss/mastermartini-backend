package cl.mastermartini.club.usuarios.dto

import cl.mastermartini.club.common.Rol
import jakarta.validation.constraints.NotBlank

enum class Acceso { NEGOCIO, MASTER_MARTINI }

data class RegistroNegocioRequest(
    @field:NotBlank val nombreNegocio: String,
    @field:NotBlank val rut: String,
    @field:NotBlank val rubro: String,
    @field:NotBlank val direccion: String,
    @field:NotBlank val telefono: String,
    val numEmpleados: Int,
    @field:NotBlank val nombreAdmin: String,
    @field:NotBlank val email: String,
    @field:NotBlank val password: String
)

data class LoginRequest(@field:NotBlank val email: String, @field:NotBlank val password: String, val acceso: Acceso)
data class RecuperarRequest(@field:NotBlank val email: String)
data class RestablecerRequest(@field:NotBlank val email: String, @field:NotBlank val codigo: String, @field:NotBlank val nuevaPassword: String)

data class TokenResponse(val token: String, val rol: Rol, val negocioId: Long?, val verificado: Boolean, val nombre: String)
data class RecuperarResponse(val codigoDemo: String?)
