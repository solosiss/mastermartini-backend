package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.claims
import cl.mastermartini.club.common.token
import cl.mastermartini.club.pedidos.dto.CrearPedidoRequest
import cl.mastermartini.club.pedidos.dto.FijarLimiteRequest
import cl.mastermartini.club.pedidos.dto.PedidoDto
import cl.mastermartini.club.pedidos.entidades.EstadoPedido
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/pedidos")
class PedidoController(private val pedidos: PedidoService) {
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    fun crear(a: Authentication, @RequestBody req: CrearPedidoRequest): PedidoDto = pedidos.crear(a.claims(), a.token(), req)

    @GetMapping fun listar(a: Authentication): List<PedidoDto> = pedidos.listar(a.claims())

    @PutMapping("/{id}/aprobar") fun aprobar(a: Authentication, @PathVariable id: Long): PedidoDto = pedidos.aprobar(a.claims(), id)
    @PutMapping("/{id}/rechazar") fun rechazar(a: Authentication, @PathVariable id: Long): PedidoDto = pedidos.rechazar(a.claims(), id)
    @PutMapping("/{id}/despachar") fun despachar(a: Authentication, @PathVariable id: Long): PedidoDto = pedidos.despachar(a.claims(), id)
    @PutMapping("/{id}/estado/{estado}") fun estado(a: Authentication, @PathVariable id: Long, @PathVariable estado: EstadoPedido): PedidoDto = pedidos.cambiarEstado(a.claims(), id, estado)
    @DeleteMapping("/{id}") fun cancelar(a: Authentication, @PathVariable id: Long): PedidoDto = pedidos.cancelar(a.claims(), id)
}

@RestController
@RequestMapping("/limite")
class LimiteController(private val limites: LimiteService) {
    @GetMapping("/{negocioId}") fun consultar(a: Authentication, @PathVariable negocioId: Long): Map<String, Int> =
        mapOf("maxUnidadesMes" to limites.consultar(a.claims(), negocioId))

    @PutMapping("/{negocioId}")
    fun fijar(a: Authentication, @PathVariable negocioId: Long, @RequestBody req: FijarLimiteRequest): Map<String, Int> =
        mapOf("maxUnidadesMes" to limites.fijar(a.claims(), negocioId, req.maxUnidadesMes))
}
