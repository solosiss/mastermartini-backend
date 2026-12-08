package cl.mastermartini.club.videos.entidades

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "video")
class Video(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(name = "leccion_id") var leccionId: Long,
    var archivo: String,
    var miniatura: String? = null,
    @Column(name = "duracion_seg") var duracionSeg: Int? = null,
    @Column(name = "tamano_bytes") var tamanoBytes: Long,
    var tipo: String,
    @Column(name = "subido_por") var subidoPor: Long,
    @Column(name = "creado_en") var creadoEn: Instant
)
