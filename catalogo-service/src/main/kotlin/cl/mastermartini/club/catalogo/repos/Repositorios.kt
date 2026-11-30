package cl.mastermartini.club.catalogo.repos

import cl.mastermartini.club.catalogo.entidades.Insumo
import cl.mastermartini.club.catalogo.entidades.Leccion
import cl.mastermartini.club.catalogo.entidades.Progreso
import cl.mastermartini.club.catalogo.entidades.Receta
import org.springframework.data.jpa.repository.JpaRepository

interface InsumoRepository : JpaRepository<Insumo, Long> {
    fun findByActivoTrueOrderById(): List<Insumo>
    fun existsByClave(clave: String): Boolean
}

interface LeccionRepository : JpaRepository<Leccion, Long>

interface RecetaRepository : JpaRepository<Receta, Long>

interface ProgresoRepository : JpaRepository<Progreso, Long> {
    fun findByUsuarioId(usuarioId: Long): List<Progreso>
    fun findByUsuarioIdAndLeccionId(usuarioId: Long, leccionId: Long): Progreso?
    fun deleteByLeccionId(leccionId: Long)
}
