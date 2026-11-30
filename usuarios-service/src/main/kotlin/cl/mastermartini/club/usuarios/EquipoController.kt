package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.claims
import cl.mastermartini.club.usuarios.dto.ActualizarMiembroRequest
import cl.mastermartini.club.usuarios.dto.ActualizarPerfilRequest
import cl.mastermartini.club.usuarios.dto.CrearComercialRequest
import cl.mastermartini.club.usuarios.dto.CrearMiembroRequest
import cl.mastermartini.club.usuarios.dto.NegocioDto
import cl.mastermartini.club.usuarios.dto.PerfilDto
import cl.mastermartini.club.usuarios.dto.UsuarioDto
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/equipo")
@PreAuthorize("hasRole('ADMIN')")
class EquipoController(private val equipo: EquipoService) {
    @GetMapping fun listar(a: Authentication): List<UsuarioDto> = equipo.listar(a.claims())

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    fun crear(a: Authentication, @Valid @RequestBody req: CrearMiembroRequest): UsuarioDto = equipo.crear(a.claims(), req)

    @PutMapping("/{id}")
    fun actualizar(a: Authentication, @PathVariable id: Long, @RequestBody req: ActualizarMiembroRequest): UsuarioDto =
        equipo.actualizar(a.claims(), id, req)

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrar(a: Authentication, @PathVariable id: Long) = equipo.borrar(a.claims(), id)
}

@RestController
@RequestMapping("/perfil")
class PerfilController(private val perfil: PerfilService) {
    @GetMapping fun obtener(a: Authentication): PerfilDto = perfil.obtener(a.claims())

    @PutMapping fun actualizar(a: Authentication, @RequestBody req: ActualizarPerfilRequest): PerfilDto = perfil.actualizar(a.claims(), req)
}

@RestController
@PreAuthorize("hasRole('COMERCIAL')")
class ComercialController(private val negocios: NegocioService, private val comerciales: ComercialService) {
    @GetMapping("/negocios") fun listar(a: Authentication): List<NegocioDto> = negocios.listar(a.claims())

    @PutMapping("/negocios/{id}/verificar")
    fun verificar(a: Authentication, @PathVariable id: Long): NegocioDto = negocios.verificar(a.claims(), id)

    @PostMapping("/comerciales") @ResponseStatus(HttpStatus.CREATED)
    fun crear(a: Authentication, @Valid @RequestBody req: CrearComercialRequest): UsuarioDto = comerciales.crear(a.claims(), req)
}
