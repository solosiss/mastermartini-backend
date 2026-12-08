package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.LeccionDto
import cl.mastermartini.club.catalogo.dto.LeccionRequest
import cl.mastermartini.club.catalogo.dto.ProgresoDto
import cl.mastermartini.club.catalogo.dto.ProgresoRequest
import cl.mastermartini.club.catalogo.dto.RecetaDto
import cl.mastermartini.club.catalogo.dto.RecetaRequest
import cl.mastermartini.club.catalogo.entidades.Leccion
import cl.mastermartini.club.catalogo.entidades.Progreso
import cl.mastermartini.club.catalogo.entidades.Receta
import cl.mastermartini.club.catalogo.repos.InsumoRepository
import cl.mastermartini.club.catalogo.repos.LeccionRepository
import cl.mastermartini.club.catalogo.repos.ProgresoRepository
import cl.mastermartini.club.catalogo.repos.RecetaRepository
import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class LeccionAdminService(
    private val lecciones: LeccionRepository,
    private val insumos: InsumoRepository,
    private val recetas: RecetaRepository,
    private val progresos: ProgresoRepository
) {
    fun crear(c: Claims, req: LeccionRequest): LeccionDto {
        exigirAdmin(c)
        validar(req)
        val l = Leccion(titulo = "", descripcion = "", categoria = "", chef = "", youtubeId = null, dificultad = "", recomendadoPara = "")
        aplicar(l, req)
        return lecciones.save(l).aDto(tieneReceta = false, receta = null)
    }

    fun actualizar(c: Claims, id: Long, req: LeccionRequest): LeccionDto {
        exigirAdmin(c)
        validar(req)
        val l = lecciones.findById(id).orElseThrow { noEncontrado() }
        aplicar(l, req)
        val receta = recetas.findById(id).orElse(null)?.let { RecetaDto(it.ingredientes.toList(), it.pasos.toList()) }
        return lecciones.save(l).aDto(tieneReceta = receta != null, receta = receta)
    }

    fun borrar(c: Claims, id: Long) {
        exigirAdmin(c)
        if (!lecciones.existsById(id)) throw noEncontrado()
        if (recetas.existsById(id)) recetas.deleteById(id)
        progresos.deleteByLeccionId(id)
        lecciones.deleteById(id)
    }

    private fun validar(req: LeccionRequest) {
        if (listOf(req.titulo, req.descripcion, req.categoria, req.chef, req.dificultad).any { it.isBlank() })
            throw datosInvalidos("Todos los campos de la lección son obligatorios.")
    }

    private fun aplicar(l: Leccion, req: LeccionRequest) {
        val ids = req.insumoIds.distinct()
        val encontrados = insumos.findAllById(ids).toList()
        if (encontrados.size != ids.size) throw ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUMO_INEXISTENTE", "Algún insumo de la lección no existe.")
        l.titulo = req.titulo.trim(); l.descripcion = req.descripcion.trim(); l.categoria = req.categoria.trim()
        l.chef = req.chef.trim(); l.youtubeId = req.youtubeId?.trim()?.takeIf { it.isNotEmpty() }; l.dificultad = req.dificultad.trim()
        l.recomendadoPara = req.recomendadoPara.joinToString(",")
        l.insumos = encontrados.toMutableSet()
    }
}

@Service
@Transactional
class RecetaService(private val lecciones: LeccionRepository, private val recetas: RecetaRepository) {
    fun guardar(c: Claims, leccionId: Long, req: RecetaRequest): RecetaDto {
        exigirAdmin(c)
        val ingredientes = req.ingredientes.map { it.trim() }
        val pasos = req.pasos.map { it.trim() }
        if (ingredientes.isEmpty() || pasos.isEmpty() || ingredientes.any { it.isEmpty() } || pasos.any { it.isEmpty() })
            throw datosInvalidos("La receta necesita ingredientes y pasos, sin líneas vacías.")
        if (!lecciones.existsById(leccionId)) throw noEncontrado()
        recetas.save(Receta(leccionId = leccionId, ingredientes = ingredientes.toMutableList(), pasos = pasos.toMutableList()))
        return RecetaDto(ingredientes, pasos)
    }
}

@Service
@Transactional
class ProgresoService(private val progresos: ProgresoRepository, private val lecciones: LeccionRepository) {
    @Transactional(readOnly = true)
    fun listar(c: Claims): List<ProgresoDto> = progresos.findByUsuarioId(c.usuarioId).map { it.aDto() }

    fun actualizar(c: Claims, leccionId: Long, req: ProgresoRequest): ProgresoDto {
        if (!lecciones.existsById(leccionId)) throw noEncontrado()
        val p = progresos.findByUsuarioIdAndLeccionId(c.usuarioId, leccionId) ?: Progreso(usuarioId = c.usuarioId, leccionId = leccionId)
        req.guardada?.let { p.guardada = it }
        req.completada?.let { p.completada = it }
        return progresos.save(p).aDto()
    }

    private fun Progreso.aDto() = ProgresoDto(leccionId, guardada, completada)
}
