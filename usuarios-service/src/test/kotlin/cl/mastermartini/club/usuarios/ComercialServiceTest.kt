package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.CrearComercialRequest
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class ComercialServiceTest {
    private val usuarios = mockk<UsuarioRepository>()
    private val encoder = BCryptPasswordEncoder(4)
    private val servicio = ComercialService(usuarios, encoder)

    @Test
    fun comercial_crear_soloComercial_conNegocioNulo() {
        assertEquals(403, assertThrows<ApiException> { servicio.crear(ADMIN_10, CrearComercialRequest("Cami", "c@mm.cl", "clave123")) }.status.value())
        val guardado = slot<Usuario>()
        every { usuarios.existsByEmail("c@mm.cl") } returns false
        every { usuarios.save(capture(guardado)) } answers { guardado.captured.also { it.id = 8 } }
        servicio.crear(COMERCIAL, CrearComercialRequest("Cami", " C@mm.cl", "clave123"))
        assertEquals(Rol.COMERCIAL, guardado.captured.rol)
        assertNull(guardado.captured.negocioId)
        assertTrue(encoder.matches("clave123", guardado.captured.passwordHash))
    }

    @Test
    fun comercial_crear_emailInvalido_da400() {
        assertEquals(400, assertThrows<ApiException> { servicio.crear(COMERCIAL, CrearComercialRequest("C", "sin-arroba", "clave123")) }.status.value())
    }

    @Test
    fun comercial_crear_emailDuplicadoOPasswordCorta_seRechaza() {
        every { usuarios.existsByEmail("c@mm.cl") } returns true
        assertEquals(409, assertThrows<ApiException> { servicio.crear(COMERCIAL, CrearComercialRequest("C", "c@mm.cl", "clave123")) }.status.value())
        assertEquals(400, assertThrows<ApiException> { servicio.crear(COMERCIAL, CrearComercialRequest("C", "d@mm.cl", "123")) }.status.value())
    }

    @Test
    fun sembrador_creaComercialSiNoExiste() {
        val guardado = slot<Usuario>()
        every { usuarios.existsByRol(Rol.COMERCIAL) } returns false
        every { usuarios.save(capture(guardado)) } answers { guardado.captured }
        ComercialSembrador(usuarios, encoder, "Jefe@MM.cl", "clave123").run(null)
        assertEquals("jefe@mm.cl", guardado.captured.email)
        assertEquals(Rol.COMERCIAL, guardado.captured.rol)
        assertTrue(encoder.matches("clave123", guardado.captured.passwordHash))
    }

    @Test
    fun sembrador_siYaExisteUnComercial_noDuplica() {
        every { usuarios.existsByRol(Rol.COMERCIAL) } returns true
        ComercialSembrador(usuarios, encoder, "jefe@mm.cl", "clave123").run(null)
        verify(exactly = 0) { usuarios.save(any()) }
    }

    @Test
    fun sembrador_sinVariablesOPasswordCorta_noArranca() {
        every { usuarios.existsByRol(Rol.COMERCIAL) } returns false
        assertThrows<IllegalStateException> { ComercialSembrador(usuarios, encoder, "", "clave123").run(null) }
        assertThrows<IllegalStateException> { ComercialSembrador(usuarios, encoder, "jefe@mm.cl", "").run(null) }
        assertThrows<IllegalStateException> { ComercialSembrador(usuarios, encoder, "jefe@mm.cl", "123").run(null) }
    }
}
