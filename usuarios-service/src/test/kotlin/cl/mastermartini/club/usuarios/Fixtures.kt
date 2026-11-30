package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.entidades.Negocio
import cl.mastermartini.club.usuarios.entidades.Usuario

val ADMIN_10 = Claims(1, Rol.ADMIN, 10, true)
val ENCARGADO_10 = Claims(2, Rol.ENCARGADO, 10, true)
val COMERCIAL = Claims(99, Rol.COMERCIAL, null, true)

fun usuarioDe(id: Long, rol: Rol, negocioId: Long? = 10, activo: Boolean = true, nombre: String = "Persona $id") =
    Usuario(id = id, negocioId = negocioId, nombre = nombre, email = "u$id@x.cl", passwordHash = "hash", rol = rol, activo = activo)

fun negocioDe(id: Long, verificado: Boolean = false) =
    Negocio(id = id, nombre = "Negocio $id", rut = "r", rubro = "PANADERIA", direccion = "d", telefono = "t", numEmpleados = 3, verificado = verificado)
