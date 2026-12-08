package cl.mastermartini.club.catalogo.entidades

import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.ManyToMany
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table

@Entity
@Table(name = "insumo")
class Insumo(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    var clave: String,
    var nombre: String,
    var descripcion: String,
    @Column(name = "imagen_recurso") var imagenRecurso: String? = null,
    @Column(name = "imagen_media_id") var imagenMediaId: Long? = null,
    var activo: Boolean = true
)

@Entity
@Table(name = "leccion")
class Leccion(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    var titulo: String,
    var descripcion: String,
    var categoria: String,
    var chef: String,
    @Column(name = "youtube_id") var youtubeId: String?,
    var dificultad: String,
    @Column(name = "recomendado_para") var recomendadoPara: String,
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "leccion_insumo", joinColumns = [JoinColumn(name = "leccion_id")], inverseJoinColumns = [JoinColumn(name = "insumo_id")])
    var insumos: MutableSet<Insumo> = mutableSetOf()
)

@Entity
@Table(name = "receta")
class Receta(
    @Id @Column(name = "leccion_id") var leccionId: Long,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "receta_ingrediente", joinColumns = [JoinColumn(name = "leccion_id")])
    @OrderColumn(name = "orden") @Column(name = "texto")
    var ingredientes: MutableList<String> = mutableListOf(),
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "receta_paso", joinColumns = [JoinColumn(name = "leccion_id")])
    @OrderColumn(name = "orden") @Column(name = "texto")
    var pasos: MutableList<String> = mutableListOf()
)

@Entity
@Table(name = "progreso")
class Progreso(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(name = "usuario_id") var usuarioId: Long,
    @Column(name = "leccion_id") var leccionId: Long,
    var guardada: Boolean = false,
    var completada: Boolean = false
)
