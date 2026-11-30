package cl.mastermartini.club.usuarios.entidades

import cl.mastermartini.club.common.Rol
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "usuario")
class Usuario(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(name = "negocio_id") var negocioId: Long?,
    var nombre: String,
    @Column(unique = true) var email: String,
    @Column(name = "password_hash") var passwordHash: String,
    @Enumerated(EnumType.STRING) var rol: Rol,
    var activo: Boolean = true,
    @Column(name = "lectura_aumentada") var lecturaAumentada: Boolean = false,
    @Column(name = "creado_en") var creadoEn: Instant = Instant.now()
)
