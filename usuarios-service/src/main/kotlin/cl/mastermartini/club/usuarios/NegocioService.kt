package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.NegocioDto
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import org.springframework.stereotype.Service

@Service
class NegocioService(private val negocios: NegocioRepository) {
    fun listar(c: Claims): List<NegocioDto> {
        exigirRol(c, Rol.ADMIN)
        return negocios.findAll().map { it.aDto() }
    }

    fun verificar(c: Claims, id: Long) = marcar(c, id, verificado = true)

    /** También sirve para quitarle la verificación a uno ya aprobado. Se puede deshacer verificándolo. */
    fun rechazar(c: Claims, id: Long) = marcar(c, id, verificado = false)

    private fun marcar(c: Claims, id: Long, verificado: Boolean): NegocioDto {
        exigirRol(c, Rol.ADMIN)
        val n = negocios.findById(id).orElseThrow { noEncontrado() }
        n.verificado = verificado
        n.rechazado = !verificado
        return negocios.save(n).aDto()
    }
}
