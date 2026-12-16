package cl.mastermartini.club.usuarios.entidades

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "negocio")
class Negocio(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    var nombre: String,
    var rut: String,
    var rubro: String,
    var direccion: String,
    var telefono: String,
    @Column(name = "num_empleados") var numEmpleados: Int,
    var verificado: Boolean = false,
    var rechazado: Boolean = false,
    @Column(name = "creado_en") var creadoEn: Instant = Instant.now()
)
