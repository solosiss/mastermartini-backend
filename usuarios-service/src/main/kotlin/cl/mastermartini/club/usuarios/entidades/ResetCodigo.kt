package cl.mastermartini.club.usuarios.entidades

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "reset_codigo")
class ResetCodigo(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(name = "usuario_id") var usuarioId: Long,
    @Column(name = "codigo_hash") var codigoHash: String,
    @Column(name = "expira_en") var expiraEn: Instant,
    var usado: Boolean = false,
    var intentos: Int = 0
)
