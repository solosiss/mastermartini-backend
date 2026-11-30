package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.ActualizarPerfilRequest
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class PerfilServiceTest {
    private val usuarios = mockk<UsuarioRepository>()
    private val negocios = mockk<NegocioRepository>()
    private val servicio = PerfilService(usuarios, negocios)

    @Test
    fun perfil_devuelveDatosPropiosYDelNegocio() {
        every { usuarios.findById(1) } returns Optional.of(usuarioDe(1, Rol.ADMIN))
        every { negocios.findById(10) } returns Optional.of(negocioDe(10))
        val p = servicio.obtener(ADMIN_10)
        assertEquals("Persona 1", p.nombre)
        assertEquals("Negocio 10", p.negocio!!.nombre)
    }

    @Test
    fun perfil_comercial_noTieneNegocio() {
        every { usuarios.findById(99) } returns Optional.of(usuarioDe(99, Rol.COMERCIAL, negocioId = null))
        assertNull(servicio.obtener(COMERCIAL).negocio)
    }

    @Test
    fun perfil_actualizar_cambiaNombreYLecturaAumentada() {
        val u = usuarioDe(2, Rol.ENCARGADO)
        every { usuarios.findById(2) } returns Optional.of(u)
        every { negocios.findById(10) } returns Optional.of(negocioDe(10))
        every { usuarios.save(any()) } answers { firstArg() }
        servicio.actualizar(ENCARGADO_10, ActualizarPerfilRequest(nombre = "Otro", lecturaAumentada = true))
        assertEquals("Otro", u.nombre)
        assertTrue(u.lecturaAumentada)
    }

    @Test
    fun perfil_soloAdminEditaLosDatosDelNegocio() {
        every { usuarios.findById(2) } returns Optional.of(usuarioDe(2, Rol.ENCARGADO))
        every { negocios.findById(10) } returns Optional.of(negocioDe(10))
        assertEquals(403, assertThrows<ApiException> {
            servicio.actualizar(ENCARGADO_10, ActualizarPerfilRequest(direccion = "Calle falsa 123"))
        }.status.value())

        val n = negocioDe(10)
        every { usuarios.findById(1) } returns Optional.of(usuarioDe(1, Rol.ADMIN))
        every { negocios.findById(10) } returns Optional.of(n)
        every { negocios.save(any()) } answers { firstArg() }
        every { usuarios.save(any()) } answers { firstArg() }
        servicio.actualizar(ADMIN_10, ActualizarPerfilRequest(direccion = "Calle nueva 1", numEmpleados = 6))
        assertEquals("Calle nueva 1", n.direccion)
        assertEquals(6, n.numEmpleados)
    }

    @Test
    fun perfil_numeroDeEmpleadosCero_seRechaza() {
        every { usuarios.findById(1) } returns Optional.of(usuarioDe(1, Rol.ADMIN))
        every { negocios.findById(10) } returns Optional.of(negocioDe(10))
        assertEquals(400, assertThrows<ApiException> { servicio.actualizar(ADMIN_10, ActualizarPerfilRequest(numEmpleados = 0)) }.status.value())
    }
}
