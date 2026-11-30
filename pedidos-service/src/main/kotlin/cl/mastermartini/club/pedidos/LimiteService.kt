package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.pedidos.entidades.LimiteNegocio
import cl.mastermartini.club.pedidos.repos.LimiteNegocioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// shortcut: valor fijo (inventado, nadie sabe cuánto cuesta una muestra); hacerlo configurable si Master Martini fija otro.
const val LIMITE_POR_DEFECTO = 30

fun sinPermiso() = ApiException(HttpStatus.FORBIDDEN, "SIN_PERMISO", "No tienes permiso para esta acción.")
fun noEncontrado() = ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", "No existe.")

@Service
@Transactional
class LimiteService(private val limites: LimiteNegocioRepository) {
    /** Unidades de muestra permitidas por mes; crea la fila con el valor por defecto la primera vez. */
    fun obtener(negocioId: Long): Int =
        limites.findById(negocioId).orElseGet { limites.save(LimiteNegocio(negocioId, LIMITE_POR_DEFECTO)) }.maxUnidadesMes

    fun fijar(c: Claims, negocioId: Long, max: Int): Int {
        if (c.rol != Rol.COMERCIAL) throw sinPermiso()
        if (max < 0) throw ApiException(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", "El tope no puede ser negativo.")
        val fila = limites.findById(negocioId).orElse(LimiteNegocio(negocioId, max))
        fila.maxUnidadesMes = max
        return limites.save(fila).maxUnidadesMes
    }

    fun consultar(c: Claims, negocioId: Long): Int {
        when (c.rol) {
            Rol.COMERCIAL -> Unit
            Rol.ADMIN, Rol.ENCARGADO -> if (negocioId != c.negocioId) throw noEncontrado()
            Rol.EMPLEADO -> throw sinPermiso()
        }
        return obtener(negocioId)
    }
}
