package cl.mastermartini.club.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus

class GlobalExceptionHandlerTest {
    @Test
    fun apiException_seTraduceAStatusYCuerpo() {
        val r = GlobalExceptionHandler().apiException(ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", "No existe"))
        assertEquals(404, r.statusCode.value())
        assertEquals(ErrorResponse("NO_ENCONTRADO", "No existe"), r.body)
    }

    @Test
    fun accesoDenegado_da403_noUn500() {
        val r = GlobalExceptionHandler().accesoDenegado(org.springframework.security.access.AccessDeniedException("x"))
        assertEquals(403, r.statusCode.value())
        assertEquals("SIN_PERMISO", r.body!!.codigo)
    }

    @Test
    fun excepcionInesperada_da500SinFiltrarDetalles() {
        val r = GlobalExceptionHandler().inesperada(IllegalStateException("clave secreta en el mensaje"))
        assertEquals(500, r.statusCode.value())
        assertEquals("ERROR_INTERNO", r.body!!.codigo)
        assertEquals(false, r.body!!.mensaje.contains("secreta"))
    }

    private val manejador = GlobalExceptionHandler()

    @Test
    fun jsonRoto_da400_noUn500() {
        val r = manejador.cuerpoInvalido(org.springframework.http.converter.HttpMessageNotReadableException("x", org.springframework.mock.http.MockHttpInputMessage(ByteArray(0))))
        assertEquals(400, r.statusCode.value())
        assertEquals("DATOS_INVALIDOS", r.body!!.codigo)
    }

    @Test
    fun validacionFallida_da400ConElPrimerMensaje() {
        val enlace = org.springframework.validation.BeanPropertyBindingResult(Any(), "req")
        enlace.addError(org.springframework.validation.FieldError("req", "email", "no puede estar vacío"))
        val parametro = org.springframework.core.MethodParameter(String::class.java.getMethod("length"), -1)
        val r = manejador.validacion(org.springframework.web.bind.MethodArgumentNotValidException(parametro, enlace))
        assertEquals(400, r.statusCode.value())
        assertEquals("email: no puede estar vacío", r.body!!.mensaje)
    }

    @Test
    fun metodoNoPermitido_da405() {
        val r = manejador.metodoNoPermitido(org.springframework.web.HttpRequestMethodNotSupportedException("GET"))
        assertEquals(405, r.statusCode.value())
        assertEquals("METODO_NO_PERMITIDO", r.body!!.codigo)
    }

    @Test
    fun rutaInexistente_da404() {
        val r = manejador.rutaInexistente(org.springframework.web.servlet.resource.NoResourceFoundException(org.springframework.http.HttpMethod.GET, "/nada"))
        assertEquals(404, r.statusCode.value())
        assertEquals("NO_ENCONTRADO", r.body!!.codigo)
    }

    @Test
    fun parametroDeRutaConTipoIncorrecto_da400() {
        val parametro = org.springframework.core.MethodParameter(String::class.java.getMethod("length"), -1)
        val r = manejador.tipoIncorrecto(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException("abc", Long::class.java, "id", parametro, null))
        assertEquals(400, r.statusCode.value())
        assertEquals("DATOS_INVALIDOS", r.body!!.codigo)
    }

    @Test
    fun excepcionInesperada_seRegistraEnElLogConSuCausa() {
        val logger = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler::class.java) as ch.qos.logback.classic.Logger
        val appender = ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>().also { it.start() }
        logger.addAppender(appender)
        try {
            manejador.inesperada(IllegalStateException("fallo real"))
        } finally {
            logger.detachAppender(appender)
        }
        val evento = appender.list.single()
        assertEquals(ch.qos.logback.classic.Level.ERROR, evento.level)
        assertEquals("fallo real", evento.throwableProxy.message)
    }
}
