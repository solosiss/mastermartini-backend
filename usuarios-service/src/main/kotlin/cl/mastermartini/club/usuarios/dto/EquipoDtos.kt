package cl.mastermartini.club.usuarios.dto

import cl.mastermartini.club.common.Rol
import jakarta.validation.constraints.NotBlank

data class UsuarioDto(val id: Long, val nombre: String, val email: String, val rol: Rol, val activo: Boolean)

data class CrearMiembroRequest(
    @field:NotBlank val nombre: String,
    @field:NotBlank val email: String,
    @field:NotBlank val password: String,
    val rol: Rol
)

data class ActualizarMiembroRequest(val nombre: String? = null, val rol: Rol? = null)

data class CrearComercialRequest(
    @field:NotBlank val nombre: String,
    @field:NotBlank val email: String,
    @field:NotBlank val password: String
)

data class NegocioDto(
    val id: Long, val nombre: String, val rut: String, val rubro: String, val direccion: String,
    val telefono: String, val numEmpleados: Int, val verificado: Boolean
)

data class PerfilDto(
    val id: Long, val nombre: String, val email: String, val rol: Rol, val lecturaAumentada: Boolean, val negocio: NegocioDto?
)

data class ActualizarPerfilRequest(
    val nombre: String? = null,
    val lecturaAumentada: Boolean? = null,
    val direccion: String? = null,
    val telefono: String? = null,
    val numEmpleados: Int? = null
)
