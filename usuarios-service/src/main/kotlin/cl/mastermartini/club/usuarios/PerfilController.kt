package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.claims
import cl.mastermartini.club.usuarios.dto.ActualizarPerfilRequest
import cl.mastermartini.club.usuarios.dto.NegocioDto
import cl.mastermartini.club.usuarios.dto.PerfilDto
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/perfil")
class PerfilController(private val perfil: PerfilService) {
    @GetMapping fun obtener(a: Authentication): PerfilDto = perfil.obtener(a.claims())

    @PutMapping fun actualizar(a: Authentication, @RequestBody req: ActualizarPerfilRequest): PerfilDto = perfil.actualizar(a.claims(), req)
}

@RestController
@PreAuthorize("hasRole('ADMIN')")
class NegocioController(private val negocios: NegocioService) {
    @GetMapping("/negocios") fun listar(a: Authentication): List<NegocioDto> = negocios.listar(a.claims())

    @PutMapping("/negocios/{id}/rechazar")
    fun rechazar(a: Authentication, @PathVariable id: Long): NegocioDto = negocios.rechazar(a.claims(), id)

    @PutMapping("/negocios/{id}/verificar")
    fun verificar(a: Authentication, @PathVariable id: Long): NegocioDto = negocios.verificar(a.claims(), id)
}
