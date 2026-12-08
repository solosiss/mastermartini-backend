package cl.mastermartini.club.usuarios

import cl.mastermartini.club.usuarios.dto.ActualizarPerfilRequest
import cl.mastermartini.club.usuarios.dto.NegocioDto
import cl.mastermartini.club.usuarios.dto.PerfilDto
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.security.core.Authentication

// Los controladores solo delegan: se prueba que pasen las claims del token y devuelvan lo del servicio.
class ControllersTest {
    private val auth = mockk<Authentication> { every { principal } returns CLIENTE_10 }
    private val adminAuth = mockk<Authentication> { every { principal } returns ADMIN_MM }

    @Test
    fun perfilDelegaConLasClaimsDelToken() {
        val servicio = mockk<PerfilService>()
        val dto = mockk<PerfilDto>()
        val req = mockk<ActualizarPerfilRequest>()
        every { servicio.obtener(CLIENTE_10) } returns dto
        every { servicio.actualizar(CLIENTE_10, req) } returns dto
        val c = PerfilController(servicio)
        assertEquals(dto, c.obtener(auth))
        assertEquals(dto, c.actualizar(auth, req))
    }

    @Test
    fun negociosDelegaConLasClaimsDelAdmin() {
        val servicio = mockk<NegocioService>()
        val dto = mockk<NegocioDto>()
        every { servicio.listar(ADMIN_MM) } returns listOf(dto)
        every { servicio.verificar(ADMIN_MM, 7) } returns dto
        val c = NegocioController(servicio)
        assertEquals(listOf(dto), c.listar(adminAuth))
        assertEquals(dto, c.verificar(adminAuth, 7))
        verify { servicio.verificar(ADMIN_MM, 7) }
    }
}
