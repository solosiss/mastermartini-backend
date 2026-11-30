package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.InsumoDto
import cl.mastermartini.club.catalogo.dto.LeccionDto
import cl.mastermartini.club.catalogo.dto.RecetaDto
import cl.mastermartini.club.catalogo.entidades.Insumo
import cl.mastermartini.club.catalogo.entidades.Leccion
import cl.mastermartini.club.catalogo.repos.InsumoRepository
import cl.mastermartini.club.catalogo.repos.LeccionRepository
import cl.mastermartini.club.catalogo.repos.RecetaRepository
import cl.mastermartini.club.catalogo.dto.InsumoRequest
import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import java.text.Normalizer
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

fun noEncontrado() = ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", "No existe.")

fun exigirComercial(c: Claims) {
    if (c.rol != Rol.COMERCIAL) throw ApiException(HttpStatus.FORBIDDEN, "SIN_PERMISO", "No tienes permiso para esta acción.")
}

fun datosInvalidos(mensaje: String) = ApiException(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", mensaje)

fun Leccion.aDto(tieneReceta: Boolean, receta: RecetaDto?) = LeccionDto(
    id = id!!, titulo = titulo, descripcion = descripcion, categoria = categoria, chef = chef, youtubeId = youtubeId,
    dificultad = dificultad, recomendadoPara = recomendadoPara.split(",").filter { it.isNotBlank() },
    insumos = insumos.filter { it.activo }.sortedBy { it.id }.map { it.aDto() }, tieneReceta = tieneReceta, receta = receta
)

fun Insumo.aDto() = InsumoDto(id!!, clave, nombre, descripcion, imagenRecurso, imagenMediaId)

@Service
@Transactional(readOnly = true)
class InsumoService(private val insumos: InsumoRepository) {
    fun listar(): List<InsumoDto> = insumos.findByActivoTrueOrderById().map { it.aDto() }

    fun obtener(id: Long): InsumoDto {
        val i = insumos.findById(id).orElse(null)
        if (i == null || !i.activo) throw noEncontrado()
        return i.aDto()
    }

    @Transactional
    fun crear(c: Claims, req: InsumoRequest): InsumoDto {
        exigirComercial(c)
        if (req.nombre.isBlank() || req.descripcion.isBlank()) throw datosInvalidos("El nombre y la descripción son obligatorios.")
        val clave = "prod_" + Normalizer.normalize(req.nombre.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "").replace(Regex("[^a-z0-9]+"), "_").trim('_')
        if (insumos.existsByClave(clave)) throw ApiException(HttpStatus.CONFLICT, "INSUMO_DUPLICADO", "Ya existe un insumo con ese nombre.")
        return insumos.save(
            Insumo(clave = clave, nombre = req.nombre.trim(), descripcion = req.descripcion.trim(), imagenRecurso = req.imagenRecurso, imagenMediaId = req.imagenMediaId)
        ).aDto()
    }

    @Transactional
    fun actualizar(c: Claims, id: Long, req: InsumoRequest): InsumoDto {
        exigirComercial(c)
        if (req.nombre.isBlank() || req.descripcion.isBlank()) throw datosInvalidos("El nombre y la descripción son obligatorios.")
        val i = insumos.findById(id).orElseThrow { noEncontrado() }
        i.nombre = req.nombre.trim()
        i.descripcion = req.descripcion.trim()
        i.imagenRecurso = req.imagenRecurso
        i.imagenMediaId = req.imagenMediaId
        return insumos.save(i).aDto()
    }

    @Transactional
    fun borrar(c: Claims, id: Long) {
        exigirComercial(c)
        val i = insumos.findById(id).orElseThrow { noEncontrado() }
        i.activo = false
        insumos.save(i)
    }
}

@Service
@Transactional(readOnly = true)
class LeccionService(private val lecciones: LeccionRepository, private val recetas: RecetaRepository) {
    fun listar(): List<LeccionDto> = lecciones.findAll().map { it.aDto(tieneReceta = recetas.existsById(it.id!!), receta = null) }

    fun obtener(id: Long): LeccionDto {
        val l = lecciones.findById(id).orElseThrow { noEncontrado() }
        val receta = recetas.findById(id).orElse(null)?.let { RecetaDto(it.ingredientes.toList(), it.pasos.toList()) }
        return l.aDto(tieneReceta = receta != null, receta = receta)
    }
}
