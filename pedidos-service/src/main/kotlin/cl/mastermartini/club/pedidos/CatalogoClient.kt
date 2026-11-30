package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.pedidos.dto.InsumoDto
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException

/** Única llamada entre servicios: valida que un insumo exista, reenviando el token del usuario. */
fun interface CatalogoClient {
    fun obtenerInsumo(id: Long, token: String): InsumoDto?
}

@Component
class HttpCatalogoClient(builder: RestClient.Builder, @Value("\${CATALOGO_URL:http://localhost:8082}") url: String) : CatalogoClient {
    private val http = builder.baseUrl(url).build()

    override fun obtenerInsumo(id: Long, token: String): InsumoDto? = try {
        http.get().uri("/insumos/{id}", id).header("Authorization", "Bearer $token").retrieve().body(InsumoDto::class.java)
    } catch (e: HttpClientErrorException.NotFound) {
        null
    } catch (e: RestClientException) {
        throw ApiException(HttpStatus.BAD_GATEWAY, "CATALOGO_NO_DISPONIBLE", "No se pudo consultar el catálogo; inténtalo de nuevo.")
    }
}
