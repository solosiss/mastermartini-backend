package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.entidades.Insumo
import cl.mastermartini.club.catalogo.entidades.Leccion
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol

val COMERCIAL = Claims(99, Rol.COMERCIAL, null, true)
val ADMIN_10 = Claims(1, Rol.ADMIN, 10, true)
val EMPLEADO_10 = Claims(3, Rol.EMPLEADO, 10, true)

fun insumoDe(id: Long, activo: Boolean = true, nombre: String = "Insumo $id") =
    Insumo(id = id, clave = "prod_$id", nombre = nombre, descripcion = "Descripción $id", imagenRecurso = null, imagenMediaId = null, activo = activo)

fun leccionDe(id: Long, vararg insumos: Insumo) = Leccion(
    id = id, titulo = "Lección $id", descripcion = "d", categoria = "Recetas", chef = "Chef", youtubeId = "yt$id",
    dificultad = "Básico", recomendadoPara = "PANADERIA_PASTELERIA,RETAIL", insumos = insumos.toMutableSet()
)
