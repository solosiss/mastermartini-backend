package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.InsumoDto
import cl.mastermartini.club.catalogo.dto.InsumoRequest
import cl.mastermartini.club.catalogo.dto.LeccionDto
import cl.mastermartini.club.catalogo.dto.LeccionRequest
import cl.mastermartini.club.catalogo.dto.ProgresoDto
import cl.mastermartini.club.catalogo.dto.ProgresoRequest
import cl.mastermartini.club.catalogo.dto.RecetaDto
import cl.mastermartini.club.catalogo.dto.RecetaRequest
import cl.mastermartini.club.common.claims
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
@RequestMapping("/insumos")
class InsumoController(private val insumos: InsumoService) {
    @GetMapping fun listar(): List<InsumoDto> = insumos.listar()
    @GetMapping("/{id}") fun obtener(@PathVariable id: Long): InsumoDto = insumos.obtener(id)

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('COMERCIAL')")
    fun crear(a: Authentication, @RequestBody req: InsumoRequest): InsumoDto = insumos.crear(a.claims(), req)

    @PutMapping("/{id}") @PreAuthorize("hasRole('COMERCIAL')")
    fun actualizar(a: Authentication, @PathVariable id: Long, @RequestBody req: InsumoRequest): InsumoDto = insumos.actualizar(a.claims(), id, req)

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('COMERCIAL')")
    fun borrar(a: Authentication, @PathVariable id: Long) = insumos.borrar(a.claims(), id)
}

@RestController
@RequestMapping("/lecciones")
class LeccionController(
    private val lecciones: LeccionService,
    private val admin: LeccionAdminService,
    private val recetas: RecetaService
) {
    @GetMapping fun listar(): List<LeccionDto> = lecciones.listar()
    @GetMapping("/{id}") fun obtener(@PathVariable id: Long): LeccionDto = lecciones.obtener(id)

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('COMERCIAL')")
    fun crear(a: Authentication, @RequestBody req: LeccionRequest): LeccionDto = admin.crear(a.claims(), req)

    @PutMapping("/{id}") @PreAuthorize("hasRole('COMERCIAL')")
    fun actualizar(a: Authentication, @PathVariable id: Long, @RequestBody req: LeccionRequest): LeccionDto = admin.actualizar(a.claims(), id, req)

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('COMERCIAL')")
    fun borrar(a: Authentication, @PathVariable id: Long) = admin.borrar(a.claims(), id)

    @PutMapping("/{id}/receta") @PreAuthorize("hasRole('COMERCIAL')")
    fun guardarReceta(a: Authentication, @PathVariable id: Long, @RequestBody req: RecetaRequest): RecetaDto = recetas.guardar(a.claims(), id, req)
}

@RestController
@RequestMapping("/progreso")
class ProgresoController(private val progreso: ProgresoService) {
    @GetMapping fun listar(a: Authentication): List<ProgresoDto> = progreso.listar(a.claims())

    @PutMapping("/{leccionId}")
    fun actualizar(a: Authentication, @PathVariable leccionId: Long, @RequestBody req: ProgresoRequest): ProgresoDto =
        progreso.actualizar(a.claims(), leccionId, req)
}
