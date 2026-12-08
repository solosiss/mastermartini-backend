package cl.mastermartini.club.catalogo.dto

data class InsumoDto(val id: Long, val clave: String, val nombre: String, val descripcion: String, val imagenRecurso: String?, val imagenMediaId: Long?)

data class RecetaDto(val ingredientes: List<String>, val pasos: List<String>)

data class LeccionDto(
    val id: Long, val titulo: String, val descripcion: String, val categoria: String, val chef: String,
    val youtubeId: String?, val dificultad: String, val recomendadoPara: List<String>,
    val insumos: List<InsumoDto>, val tieneReceta: Boolean, val receta: RecetaDto?
)

data class InsumoRequest(val nombre: String, val descripcion: String, val imagenRecurso: String? = null, val imagenMediaId: Long? = null)

data class RecetaRequest(val ingredientes: List<String>, val pasos: List<String>)

data class LeccionRequest(
    val titulo: String, val descripcion: String, val categoria: String, val chef: String, val youtubeId: String? = null,
    val dificultad: String, val recomendadoPara: List<String>, val insumoIds: List<Long>
)

data class ProgresoRequest(val guardada: Boolean? = null, val completada: Boolean? = null)

data class ProgresoDto(val leccionId: Long, val guardada: Boolean, val completada: Boolean)
