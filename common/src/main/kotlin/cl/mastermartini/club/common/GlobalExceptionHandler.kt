package cl.mastermartini.club.common

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(ApiException::class)
    fun apiException(e: ApiException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(e.status).body(ErrorResponse(e.codigo, e.message ?: ""))

    @ExceptionHandler(AccessDeniedException::class)
    fun accesoDenegado(e: AccessDeniedException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.FORBIDDEN).body(ErrorResponse("SIN_PERMISO", "No tienes permiso para esta acción."))

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun cuerpoInvalido(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> =
        ResponseEntity.badRequest().body(ErrorResponse("DATOS_INVALIDOS", "El cuerpo de la petición no es válido."))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun validacion(e: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val primero = e.bindingResult.fieldErrors.firstOrNull()
        val mensaje = primero?.let { "${it.field}: ${it.defaultMessage}" } ?: "Los datos enviados no son válidos."
        return ResponseEntity.badRequest().body(ErrorResponse("DATOS_INVALIDOS", mensaje))
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun tipoIncorrecto(e: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> =
        ResponseEntity.badRequest().body(ErrorResponse("DATOS_INVALIDOS", "El parámetro '${e.name}' no tiene un valor válido."))

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun metodoNoPermitido(e: HttpRequestMethodNotSupportedException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(ErrorResponse("METODO_NO_PERMITIDO", "Ese método no está permitido en esta ruta."))

    @ExceptionHandler(NoResourceFoundException::class)
    fun rutaInexistente(e: NoResourceFoundException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse("NO_ENCONTRADO", "No existe."))

    @ExceptionHandler(Exception::class)
    fun inesperada(e: Exception): ResponseEntity<ErrorResponse> {
        log.error("Error inesperado", e)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErrorResponse("ERROR_INTERNO", "Ocurrió un error inesperado."))
    }
}
