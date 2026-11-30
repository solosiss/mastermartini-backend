package cl.mastermartini.club.common

import org.springframework.http.HttpStatus

class ApiException(val status: HttpStatus, val codigo: String, mensaje: String) : RuntimeException(mensaje)

data class ErrorResponse(val codigo: String, val mensaje: String)
