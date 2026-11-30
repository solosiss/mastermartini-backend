package cl.mastermartini.club.common

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.Authentication
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.filter.OncePerRequestFilter

fun escribirError(res: HttpServletResponse, mapper: ObjectMapper, status: Int, error: ErrorResponse) {
    res.status = status
    res.characterEncoding = "UTF-8"
    res.contentType = MediaType.APPLICATION_JSON_VALUE
    res.writer.write(mapper.writeValueAsString(error))
}

fun Authentication.claims(): Claims = principal as Claims

/** Token crudo (Pedidos lo reenvía a Catálogo). */
fun Authentication.token(): String = credentials as String

class JwtFiltro(private val jwt: JwtService) : OncePerRequestFilter() {
    override fun doFilterInternal(req: HttpServletRequest, res: HttpServletResponse, chain: FilterChain) {
        val token = req.getHeader("Authorization")?.takeIf { it.startsWith("Bearer ") }?.substring(7)
        val claims = token?.let { jwt.validar(it) }
        if (claims != null) {
            SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
                claims, token, listOf(SimpleGrantedAuthority("ROLE_${claims.rol.name}"))
            )
        }
        chain.doFilter(req, res)
    }
}

@Configuration
@EnableMethodSecurity
class SeguridadConfig {
    @Bean
    fun jwtService(@Value("\${JWT_SECRET}") secret: String) = JwtService(secret)

    @Bean
    fun filtros(
        http: HttpSecurity,
        jwt: JwtService,
        mapper: ObjectMapper,
        @Value("\${seguridad.rutas-publicas:/actuator/health}") rutasPublicas: List<String>
    ): SecurityFilterChain {
        http.csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { a ->
                a.requestMatchers(*rutasPublicas.toTypedArray()).permitAll()
                a.anyRequest().authenticated()
            }
            .exceptionHandling {
                it.authenticationEntryPoint { _, res, _ -> escribirError(res, mapper, 401, ErrorResponse("NO_AUTENTICADO", "Inicia sesión para continuar.")) }
                it.accessDeniedHandler { _, res, _ -> escribirError(res, mapper, 403, ErrorResponse("SIN_PERMISO", "No tienes permiso para esta acción.")) }
            }
            .addFilterBefore(JwtFiltro(jwt), UsernamePasswordAuthenticationFilter::class.java)
        return http.build()
    }
}
