package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.NegocioDto
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import org.springframework.stereotype.Service

@Service
class NegocioService(private val negocios: NegocioRepository) {
    fun listar(c: Claims): List<NegocioDto> {
        exigirRol(c, Rol.COMERCIAL)
        return negocios.findAll().map { it.aDto() }
    }

    fun verificar(c: Claims, id: Long): NegocioDto {
        exigirRol(c, Rol.COMERCIAL)
        val n = negocios.findById(id).orElseThrow { noEncontrado() }
        n.verificado = true
        return negocios.save(n).aDto()
    }
}
