package cl.mastermartini.club.pedidos.entidades

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.time.Instant

enum class EstadoPedido { PENDIENTE, APROBADO, RECHAZADO, DESPACHADO, ENTREGADO, CANCELADO }

@Entity
@Table(name = "pedido")
class Pedido(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(name = "negocio_id") var negocioId: Long,
    @Column(name = "usuario_id") var usuarioId: Long,
    @Enumerated(EnumType.STRING) var estado: EstadoPedido,
    var notas: String = "",
    @Column(name = "direccion_envio") var direccionEnvio: String,
    @Column(name = "creado_en") var creadoEn: Instant,
    @Column(name = "actualizado_en") var actualizadoEn: Instant,
    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "pedido_id", nullable = false)
    var items: MutableList<PedidoItem> = mutableListOf()
)

@Entity
@Table(name = "pedido_item")
class PedidoItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(name = "insumo_id") var insumoId: Long,
    @Column(name = "insumo_nombre") var insumoNombre: String,
    var cantidad: Int
)

@Entity
@Table(name = "limite_negocio")
class LimiteNegocio(
    @Id @Column(name = "negocio_id") var negocioId: Long,
    @Column(name = "max_unidades_mes") var maxUnidadesMes: Int
)
