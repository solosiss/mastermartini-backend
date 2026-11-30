package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.claims
import cl.mastermartini.club.usuarios.dto.LoginRequest
import cl.mastermartini.club.usuarios.dto.RecuperarRequest
import cl.mastermartini.club.usuarios.dto.RecuperarResponse
import cl.mastermartini.club.usuarios.dto.RegistroNegocioRequest
import cl.mastermartini.club.usuarios.dto.RestablecerRequest
import cl.mastermartini.club.usuarios.dto.TokenResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(private val auth: AuthService) {
    @PostMapping("/registro-negocio") @ResponseStatus(HttpStatus.CREATED)
    fun registro(@Valid @RequestBody req: RegistroNegocioRequest): TokenResponse = auth.registrarNegocio(req)

    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): TokenResponse = auth.login(req)

    @PostMapping("/renovar")
    fun renovar(authn: Authentication): TokenResponse = auth.renovar(authn.claims().usuarioId)

    @PostMapping("/recuperar")
    fun recuperar(@Valid @RequestBody req: RecuperarRequest): RecuperarResponse = auth.recuperar(req.email)

    @PostMapping("/restablecer") @ResponseStatus(HttpStatus.NO_CONTENT)
    fun restablecer(@Valid @RequestBody req: RestablecerRequest) = auth.restablecer(req.email, req.codigo, req.nuevaPassword)
}
