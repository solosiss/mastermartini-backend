package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.JwtService
import cl.mastermartini.club.common.Rol
import cl.mastermartini.club.usuarios.dto.Acceso
import cl.mastermartini.club.usuarios.dto.LoginRequest
import cl.mastermartini.club.usuarios.dto.RecuperarResponse
import cl.mastermartini.club.usuarios.dto.RegistroNegocioRequest
import cl.mastermartini.club.usuarios.dto.TokenResponse
import cl.mastermartini.club.usuarios.entidades.Negocio
import cl.mastermartini.club.usuarios.entidades.ResetCodigo
import cl.mastermartini.club.usuarios.entidades.Usuario
import cl.mastermartini.club.usuarios.repos.NegocioRepository
import cl.mastermartini.club.usuarios.repos.ResetCodigoRepository
import cl.mastermartini.club.usuarios.repos.UsuarioRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration

const val PASSWORD_MINIMA = 6
private const val MAX_INTENTOS_CODIGO = 5

fun normalizarEmail(email: String) = email.trim().lowercase()

@Service
class AuthService(
    private val negocios: NegocioRepository,
    private val usuarios: UsuarioRepository,
    private val resets: ResetCodigoRepository,
    private val encoder: PasswordEncoder,
    private val jwt: JwtService,
    private val clock: Clock,
    private val correo: CorreoCodigos,
    @Value("\${MODO_DEMO:false}") private val modoDemo: Boolean
) {
    // Se compara contra este hash cuando el correo no existe, para que el tiempo de respuesta no delate cuentas.
    private val hashFalso: String = encoder.encode("no-existe")

    fun registrarNegocio(req: RegistroNegocioRequest): TokenResponse {
        if (req.password.length < PASSWORD_MINIMA) throw datosInvalidos("La contraseña debe tener al menos $PASSWORD_MINIMA caracteres.")
        if (req.numEmpleados < 1) throw datosInvalidos("Indica cuántas personas trabajan en tu negocio.")
        val email = correoValido(req.email)
        if (usuarios.existsByEmail(email)) throw ApiException(HttpStatus.CONFLICT, "EMAIL_DUPLICADO", "Ese correo ya está registrado.")

        val negocio = negocios.save(
            Negocio(
                nombre = req.nombreNegocio.trim(), rut = req.rut.trim(), rubro = req.rubro.trim(), direccion = req.direccion.trim(),
                telefono = req.telefono.trim(), numEmpleados = req.numEmpleados, verificado = false
            )
        )
        val cliente = usuarios.save(
            Usuario(negocioId = negocio.id, nombre = req.nombreAdmin.trim(), email = email, passwordHash = encoder.encode(req.password), rol = Rol.CLIENTE)
        )
        return token(cliente, negocio)
    }

    fun login(req: LoginRequest): TokenResponse {
        val usuario = usuarios.findByEmail(normalizarEmail(req.email))
        val claveOk = encoder.matches(req.password, usuario?.passwordHash ?: hashFalso)
        if (usuario == null || !claveOk || !usuario.activo || !accesoCoincide(usuario.rol, req.acceso)) throw credencialesInvalidas()
        return token(usuario)
    }

    fun renovar(usuarioId: Long): TokenResponse {
        val usuario = usuarios.findById(usuarioId).orElse(null)
        if (usuario == null || !usuario.activo) throw credencialesInvalidas()
        return token(usuario)
    }

    fun recuperar(email: String): RecuperarResponse {
        val usuario = usuarios.findByEmail(normalizarEmail(email)) ?: throw ApiException(HttpStatus.NOT_FOUND, "CUENTA_NO_ENCONTRADA", "Cuenta no encontrada.")
        val codigo = "%06d".format(SecureRandom().nextInt(1_000_000))
        resets.save(
            ResetCodigo(usuarioId = usuario.id!!, codigoHash = encoder.encode(codigo), expiraEn = clock.instant().plus(Duration.ofMinutes(15)))
        )
        if (modoDemo) return RecuperarResponse(codigo)
        correo.enviar(usuario.email, codigo)
        return RecuperarResponse(null)
    }

    fun restablecer(email: String, codigo: String, nuevaPassword: String) {
        if (nuevaPassword.length < PASSWORD_MINIMA) throw datosInvalidos("La contraseña debe tener al menos $PASSWORD_MINIMA caracteres.")
        val usuario = usuarios.findByEmail(normalizarEmail(email)) ?: throw codigoInvalido()
        val reset = resets.findFirstByUsuarioIdAndUsadoFalseOrderByExpiraEnDesc(usuario.id!!) ?: throw codigoInvalido()
        if (reset.expiraEn.isBefore(clock.instant())) throw codigoInvalido()
        if (!encoder.matches(codigo, reset.codigoHash)) {
            reset.intentos++
            if (reset.intentos >= MAX_INTENTOS_CODIGO) reset.usado = true
            resets.save(reset)
            throw codigoInvalido()
        }
        usuario.passwordHash = encoder.encode(nuevaPassword)
        reset.usado = true
        usuarios.save(usuario)
        resets.save(reset)
    }

    private fun accesoCoincide(rol: Rol, acceso: Acceso) =
        if (rol == Rol.ADMIN) acceso == Acceso.MASTER_MARTINI else acceso == Acceso.NEGOCIO

    private fun token(usuario: Usuario, negocioConocido: Negocio? = null): TokenResponse {
        val negocio = negocioConocido ?: usuario.negocioId?.let { negocios.findById(it).orElse(null) }
        val verificado = if (usuario.rol == Rol.ADMIN) true else negocio?.verificado ?: false
        val claims = Claims(usuario.id!!, usuario.rol, usuario.negocioId, verificado)
        return TokenResponse(jwt.emitir(claims), usuario.rol, usuario.negocioId, verificado, usuario.nombre)
    }

    private fun credencialesInvalidas() = ApiException(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", "Correo o contraseña incorrectos.")
    private fun codigoInvalido() = ApiException(HttpStatus.BAD_REQUEST, "CODIGO_INVALIDO", "El código no es válido o ya venció.")
    private fun datosInvalidos(mensaje: String) = ApiException(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", mensaje)
}
