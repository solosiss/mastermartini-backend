package cl.mastermartini.club.usuarios.repos

import cl.mastermartini.club.usuarios.entidades.Negocio
import cl.mastermartini.club.usuarios.entidades.ResetCodigo
import cl.mastermartini.club.usuarios.entidades.Usuario
import org.springframework.data.jpa.repository.JpaRepository

interface NegocioRepository : JpaRepository<Negocio, Long>

interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByEmail(email: String): Usuario?
    fun existsByEmail(email: String): Boolean
    fun findByNegocioIdAndActivoTrue(negocioId: Long): List<Usuario>
    fun existsByRol(rol: cl.mastermartini.club.common.Rol): Boolean
}

interface ResetCodigoRepository : JpaRepository<ResetCodigo, Long> {
    fun findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(usuarioId: Long): ResetCodigo?
}
