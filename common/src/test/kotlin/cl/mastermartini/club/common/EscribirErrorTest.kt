package cl.mastermartini.club.common

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletResponse

class EscribirErrorTest {
    @Test
    fun errorDeSeguridad_seEscribeEnUtf8ConSusTildes() {
        val res = MockHttpServletResponse()
        escribirError(res, jacksonObjectMapper(), 401, ErrorResponse("NO_AUTENTICADO", "Inicia sesión para continuar."))
        assertEquals(401, res.status)
        assertEquals("Inicia sesión para continuar.", jacksonObjectMapper().readTree(res.getContentAsString(Charsets.UTF_8))["mensaje"].asText())
        assertEquals("UTF-8", res.characterEncoding)
    }
}
