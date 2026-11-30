package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.ActualizarMiembroRequest
import cl.mastermartini.club.usuarios.dto.CrearMiembroRequest
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.util.Optional

class EquipoServiceTest {
    private val usuarios = mockk<UsuarioRepository>()
    private val encoder = BCryptPasswordEncoder(4)
    private val servicio = EquipoService(usuarios, encoder)

    private fun codigo(bloque: () -> Unit) = assertThrows<ApiException> { bloque() }

    @Test
    fun equipo_adminSoloVeASuPropioNegocio() {
        every { usuarios.findByNegocioIdAndActivoTrue(10) } returns listOf(usuarioDe(1, Rol.ADMIN), usuarioDe(2, Rol.ENCARGADO))
        assertEquals(listOf(1L, 2L), servicio.listar(ADMIN_10).map { it.id })
        verify(exactly = 0) { usuarios.findByNegocioIdAndActivoTrue(neq(10)) }
    }

    @Test
    fun equipo_encargadoOEmpleado_noPuedeGestionar() {
        assertEquals(403, codigo { servicio.listar(ENCARGADO_10) }.status.value())
    }

    @Test
    fun equipo_crear_guardaConElNegocioDelTokenYPasswordHasheada() {
        val guardado = slot<Usuario>()
        every { usuarios.existsByEmail("nuevo@x.cl") } returns false
        every { usuarios.save(capture(guardado)) } answers { guardado.captured.also { it.id = 5 } }

        val dto = servicio.crear(ADMIN_10, CrearMiembroRequest("Luis", " Nuevo@X.cl ", "clave123", Rol.ENCARGADO))

        assertEquals(10L, guardado.captured.negocioId)
        assertEquals("nuevo@x.cl", guardado.captured.email)
        assertTrue(encoder.matches("clave123", guardado.captured.passwordHash))
        assertEquals(Rol.ENCARGADO, dto.rol)
    }

    @Test
    fun equipo_crearConRolAdminOComercial_seRechaza() {
        assertEquals(400, codigo { servicio.crear(ADMIN_10, CrearMiembroRequest("x", "x@x.cl", "clave123", Rol.ADMIN)) }.status.value())
        assertEquals(400, codigo { servicio.crear(ADMIN_10, CrearMiembroRequest("x", "x@x.cl", "clave123", Rol.COMERCIAL)) }.status.value())
    }

    @Test
    fun equipo_crearConEmailInvalido_da400() {
        assertEquals(400, codigo { servicio.crear(ADMIN_10, CrearMiembroRequest("x", "sin-arroba", "clave123", Rol.EMPLEADO)) }.status.value())
    }

    @Test
    fun equipo_crearConEmailDuplicadoOPasswordCorta_seRechaza() {
        every { usuarios.existsByEmail("x@x.cl") } returns true
        assertEquals(409, codigo { servicio.crear(ADMIN_10, CrearMiembroRequest("x", "x@x.cl", "clave123", Rol.EMPLEADO)) }.status.value())
        assertEquals(400, codigo { servicio.crear(ADMIN_10, CrearMiembroRequest("x", "y@x.cl", "123", Rol.EMPLEADO)) }.status.value())
    }

    @Test
    fun equipo_actualizarUsuarioDeOtroNegocio_da404() {
        every { usuarios.findById(7) } returns Optional.of(usuarioDe(7, Rol.EMPLEADO, negocioId = 11))
        assertEquals(404, codigo { servicio.actualizar(ADMIN_10, 7, ActualizarMiembroRequest(nombre = "Hack")) }.status.value())
    }

    @Test
    fun equipo_actualizar_cambiaNombreYRol() {
        val u = usuarioDe(7, Rol.EMPLEADO)
        every { usuarios.findById(7) } returns Optional.of(u)
        every { usuarios.save(any()) } answers { firstArg() }
        val dto = servicio.actualizar(ADMIN_10, 7, ActualizarMiembroRequest(nombre = "Nuevo Nombre", rol = Rol.ENCARGADO))
        assertEquals("Nuevo Nombre", dto.nombre)
        assertEquals(Rol.ENCARGADO, u.rol)
    }

    @Test
    fun equipo_actualizarARolAdmin_seRechaza() {
        every { usuarios.findById(7) } returns Optional.of(usuarioDe(7, Rol.EMPLEADO))
        assertEquals(400, codigo { servicio.actualizar(ADMIN_10, 7, ActualizarMiembroRequest(rol = Rol.ADMIN)) }.status.value())
    }

    @Test
    fun equipo_borrarseASiMismo_seRechaza() {
        every { usuarios.findById(1) } returns Optional.of(usuarioDe(1, Rol.ADMIN))
        assertEquals(400, codigo { servicio.borrar(ADMIN_10, 1) }.status.value())
    }

    @Test
    fun equipo_degradarOBorrarAUnAdmin_seRechazaYNoDejaAlNegocioSinAdmin() {
        every { usuarios.findById(3) } returns Optional.of(usuarioDe(3, Rol.ADMIN))
        assertEquals(400, codigo { servicio.actualizar(ADMIN_10, 3, ActualizarMiembroRequest(rol = Rol.EMPLEADO)) }.status.value())
        assertEquals(400, codigo { servicio.borrar(ADMIN_10, 3) }.status.value())
        verify(exactly = 0) { usuarios.save(any()) }
    }

    @Test
    fun equipo_borrar_hacePasarAActivoFalse() {
        val u = usuarioDe(7, Rol.EMPLEADO)
        every { usuarios.findById(7) } returns Optional.of(u)
        every { usuarios.save(any()) } answers { firstArg() }
        servicio.borrar(ADMIN_10, 7)
        assertFalse(u.activo)
    }
}
