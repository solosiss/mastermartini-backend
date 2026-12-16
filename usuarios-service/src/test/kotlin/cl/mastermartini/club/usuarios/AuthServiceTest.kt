package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.JwtService
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.Acceso
import cl.mastermartini.club.usuarios.dto.LoginRequest
import cl.mastermartini.club.usuarios.dto.RegistroNegocioRequest
import cl.mastermartini.club.usuarios.entidades.Negocio
import cl.mastermartini.club.usuarios.entidades.ResetCodigo
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import cl.mastermartini.club.usuarios.repos.ResetCodigoRepository
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.Optional

class AuthServiceTest {
    private val ahora = Instant.parse("2026-11-21T12:00:00Z")
    private val clock = Clock.fixed(ahora, ZoneOffset.UTC)
    private val encoder = BCryptPasswordEncoder(4)
    private val jwt = JwtService("una-clave-de-prueba-de-al-menos-32-bytes!!", Duration.ofHours(4), clock)
    private val negocios = mockk<NegocioRepository>()
    private val usuarios = mockk<UsuarioRepository>()
    private val resets = mockk<ResetCodigoRepository>()

    private val correo = mockk<CorreoCodigos>(relaxed = true)

    private fun servicio(modoDemo: Boolean = true) = AuthService(negocios, usuarios, resets, encoder, jwt, clock, correo, modoDemo)

    private fun registro(email: String = "a@x.cl", password: String = "secreto1", empleados: Int = 3) = RegistroNegocioRequest(
        nombreNegocio = "Panadería Sol", rut = "76.123.456-7", rubro = "PANADERIA", direccion = "Calle 1", telefono = "+56 9 1111 1111",
        numEmpleados = empleados, nombreAdmin = "Ana", email = email, password = password
    )

    private fun usuario(rol: Rol, negocioId: Long?, activo: Boolean = true, password: String = "secreto1") = Usuario(
        id = 20, negocioId = negocioId, nombre = "Ana", email = "a@x.cl", passwordHash = encoder.encode(password), rol = rol, activo = activo
    )

    private fun negocio(verificado: Boolean) = Negocio(
        id = 10, nombre = "Panadería Sol", rut = "r", rubro = "PANADERIA", direccion = "d", telefono = "t", numEmpleados = 3, verificado = verificado
    )

    private fun stubUsuario(u: Usuario?, negocio: Negocio? = null) {
        every { usuarios.findByEmail("a@x.cl") } returns u
        if (u?.id != null) every { usuarios.findById(u.id!!) } returns Optional.of(u)
        if (negocio != null) every { negocios.findById(10) } returns Optional.of(negocio)
    }

    private fun credencialesInvalidas(bloque: () -> Unit) {
        val e = assertThrows<ApiException> { bloque() }
        assertEquals(401, e.status.value())
        assertEquals("CREDENCIALES_INVALIDAS", e.codigo)
    }

    @Test
    fun registro_creaNegocioNoVerificadoYAdminConPasswordHasheada() {
        val negocioGuardado = slot<Negocio>()
        val usuarioGuardado = slot<Usuario>()
        every { usuarios.existsByEmail("a@x.cl") } returns false
        every { negocios.save(capture(negocioGuardado)) } answers { negocioGuardado.captured.also { it.id = 10 } }
        every { usuarios.save(capture(usuarioGuardado)) } answers { usuarioGuardado.captured.also { it.id = 20 } }

        val r = servicio().registrarNegocio(registro())

        assertFalse(negocioGuardado.captured.verificado)
        assertEquals(3, negocioGuardado.captured.numEmpleados)
        assertEquals(Rol.CLIENTE, usuarioGuardado.captured.rol)
        assertEquals(10L, usuarioGuardado.captured.negocioId)
        assertNotEquals("secreto1", usuarioGuardado.captured.passwordHash)
        assertTrue(encoder.matches("secreto1", usuarioGuardado.captured.passwordHash))
        assertEquals(Claims(20, Rol.CLIENTE, 10, false), jwt.validar(r.token))
    }

    @Test
    fun registro_emailDuplicadoConMayusculasYEspacios_seRechaza() {
        every { usuarios.existsByEmail("a@x.cl") } returns true
        val e = assertThrows<ApiException> { servicio().registrarNegocio(registro(email = " A@x.cl ")) }
        assertEquals(409, e.status.value())
        assertEquals("EMAIL_DUPLICADO", e.codigo)
    }

    @Test
    fun registro_emailInvalido_da400EnEspanol_ySinTocarLaBase() {
        for (malo in listOf("sin-arroba", "a@", "@x.cl", "a b@x.cl", "a@x")) {
            val e = assertThrows<ApiException> { servicio().registrarNegocio(registro(email = malo)) }
            assertEquals(400, e.status.value())
            assertEquals("Ingresa un correo válido.", e.message)
        }
    }

    @Test
    fun registro_passwordCortaONumeroDeEmpleadosCero_seRechaza() {
        every { usuarios.existsByEmail(any()) } returns false
        assertEquals(400, assertThrows<ApiException> { servicio().registrarNegocio(registro(password = "12345")) }.status.value())
        assertEquals(400, assertThrows<ApiException> { servicio().registrarNegocio(registro(empleados = 0)) }.status.value())
    }

    @Test
    fun login_valido_devuelveTokenConClaimsDelNegocio() {
        stubUsuario(usuario(Rol.CLIENTE, 10), negocio(verificado = true))
        val r = servicio().login(LoginRequest("A@x.cl ", "secreto1", Acceso.NEGOCIO))
        assertEquals(Claims(20, Rol.CLIENTE, 10, true), jwt.validar(r.token))
        assertEquals(Rol.CLIENTE, r.rol)
    }

    @Test
    fun login_adminPorMasterMartini_tieneNegocioNuloYVerificadoVerdadero() {
        stubUsuario(usuario(Rol.ADMIN, null))
        val r = servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.MASTER_MARTINI))
        assertEquals(Claims(20, Rol.ADMIN, null, true), jwt.validar(r.token))
    }

    @Test
    fun login_claveIncorrecta_daCredencialesInvalidas() {
        stubUsuario(usuario(Rol.CLIENTE, 10), negocio(true))
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "otra-clave", Acceso.NEGOCIO)) }
    }

    @Test
    fun login_correoInexistente_daElMismoError() {
        stubUsuario(null)
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.NEGOCIO)) }
    }

    @Test
    fun login_accesoNegocioConUsuarioComercial_daElMismoErrorQueClaveIncorrecta() {
        stubUsuario(usuario(Rol.ADMIN, null))
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.NEGOCIO)) }
    }

    @Test
    fun login_accesoMasterMartiniConUsuarioAdmin_daElMismoError() {
        stubUsuario(usuario(Rol.CLIENTE, 10), negocio(true))
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.MASTER_MARTINI)) }
    }

    @Test
    fun login_usuarioInactivo_seRechaza() {
        stubUsuario(usuario(Rol.CLIENTE, 10, activo = false), negocio(true))
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.NEGOCIO)) }
    }

    @Test
    fun renovar_devuelveClaimsActualesDelUsuario() {
        stubUsuario(usuario(Rol.CLIENTE, 10), negocio(verificado = true))
        assertEquals(Claims(20, Rol.CLIENTE, 10, true), jwt.validar(servicio().renovar(20).token))
    }

    @Test
    fun renovar_usuarioInactivo_seRechaza() {
        stubUsuario(usuario(Rol.CLIENTE, 10, activo = false), negocio(true))
        credencialesInvalidas { servicio().renovar(20) }
    }

    @Test
    fun recuperar_generaCodigoDe6DigitosQueVenceEn15Min() {
        val guardado = slot<ResetCodigo>()
        stubUsuario(usuario(Rol.CLIENTE, 10))
        every { resets.save(capture(guardado)) } answers { guardado.captured }

        val codigo = servicio(modoDemo = true).recuperar("A@x.cl").codigoDemo

        assertNotNull(codigo)
        assertTrue(Regex("\\d{6}").matches(codigo!!))
        assertEquals(ahora.plus(Duration.ofMinutes(15)), guardado.captured.expiraEn)
        assertTrue(encoder.matches(codigo, guardado.captured.codigoHash))
        assertFalse(guardado.captured.usado)
    }

    @Test
    fun recuperar_enModoNoDemo_enviaElCodigoPorCorreoYNoLoDevuelve() {
        val guardado = slot<ResetCodigo>()
        val enviado = slot<String>()
        stubUsuario(usuario(Rol.CLIENTE, 10))
        every { resets.save(capture(guardado)) } answers { guardado.captured }
        every { correo.enviar("a@x.cl", capture(enviado)) } returns Unit
        assertNull(servicio(modoDemo = false).recuperar("a@x.cl").codigoDemo)
        assertTrue(encoder.matches(enviado.captured, guardado.captured.codigoHash))
    }

    @Test
    fun correo_siElSmtpFalla_respondeCorreoNoEnviado() {
        val sender = mockk<org.springframework.mail.javamail.JavaMailSender>()
        every { sender.send(any<org.springframework.mail.SimpleMailMessage>()) } throws org.springframework.mail.MailSendException("caído")
        val e = assertThrows<ApiException> { CorreoCodigos(sender, "club@x.cl").enviar("a@x.cl", "123456") }
        assertEquals(503, e.status.value())
        assertEquals("CORREO_NO_ENVIADO", e.codigo)
    }

    @Test
    fun recuperar_correoInexistente_daCuentaNoEncontrada() {
        stubUsuario(null)
        val e = org.junit.jupiter.api.Assertions.assertThrows(cl.mastermartini.club.common.ApiException::class.java) { servicio().recuperar("a@x.cl") }
        assertEquals("CUENTA_NO_ENCONTRADA", e.codigo)
        verify(exactly = 0) { resets.save(any()) }
    }

    private fun reset(codigo: String, expira: Instant, usado: Boolean = false) =
        ResetCodigo(id = 1, usuarioId = 20, codigoHash = encoder.encode(codigo), expiraEn = expira, usado = usado)

    @Test
    fun restablecer_codigoUsadoOVencido_seRechaza() {
        stubUsuario(usuario(Rol.CLIENTE, 10))
        every { resets.findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(20) } returns reset("123456", ahora.minusSeconds(1))
        assertEquals("CODIGO_INVALIDO", assertThrows<ApiException> { servicio().restablecer("a@x.cl", "123456", "nueva123") }.codigo)

        every { resets.findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(20) } returns null
        assertEquals("CODIGO_INVALIDO", assertThrows<ApiException> { servicio().restablecer("a@x.cl", "123456", "nueva123") }.codigo)
    }

    @Test
    fun restablecer_codigoIncorrecto_seRechaza() {
        stubUsuario(usuario(Rol.CLIENTE, 10))
        every { resets.findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(20) } returns reset("123456", ahora.plusSeconds(60))
        every { resets.save(any()) } answers { firstArg() }
        assertEquals("CODIGO_INVALIDO", assertThrows<ApiException> { servicio().restablecer("a@x.cl", "654321", "nueva123") }.codigo)
    }

    @Test
    fun restablecer_cincoIntentosFallidos_invalidanElCodigoAunqueDespuesSeaCorrecto() {
        val r = reset("123456", ahora.plusSeconds(60))
        stubUsuario(usuario(Rol.CLIENTE, 10))
        every { resets.findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(20) } answers { if (r.usado) null else r }
        every { resets.save(any()) } answers { firstArg() }
        repeat(5) { assertThrows<ApiException> { servicio().restablecer("a@x.cl", "000000", "nueva123") } }
        assertTrue(r.usado)
        assertEquals("CODIGO_INVALIDO", assertThrows<ApiException> { servicio().restablecer("a@x.cl", "123456", "nueva123") }.codigo)
    }

    @Test
    fun restablecer_codigoValido_cambiaPasswordYMarcaUsado() {
        val u = usuario(Rol.CLIENTE, 10)
        val r = reset("123456", ahora.plusSeconds(60))
        stubUsuario(u)
        every { resets.findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(20) } returns r
        every { usuarios.save(any()) } answers { firstArg() }
        every { resets.save(any()) } answers { firstArg() }

        servicio().restablecer(" A@x.cl", "123456", "nueva123")

        assertTrue(encoder.matches("nueva123", u.passwordHash))
        assertTrue(r.usado)
    }

    @Test
    fun restablecer_passwordNuevaCorta_seRechaza() {
        assertEquals(400, assertThrows<ApiException> { servicio().restablecer("a@x.cl", "123456", "123") }.status.value())
    }

    @Test
    fun login_clientePorMasterMartini_daElMismoCredencialesInvalidas() {
        stubUsuario(usuario(Rol.CLIENTE, 10), negocio(true))
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.MASTER_MARTINI)) }
    }

    @Test
    fun login_adminPorNegocio_daElMismoCredencialesInvalidas() {
        stubUsuario(usuario(Rol.ADMIN, null))
        credencialesInvalidas { servicio().login(LoginRequest("a@x.cl", "secreto1", Acceso.NEGOCIO)) }
    }
}
