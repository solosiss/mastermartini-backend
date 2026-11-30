package cl.mastermartini.club.pedidos

import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.pedidos.dto.InsumoDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient

class HttpCatalogoClientTest {
    private val builder = RestClient.builder()
    private val servidor = MockRestServiceServer.bindTo(builder).build()
    private val cliente = HttpCatalogoClient(builder, "http://catalogo:8082")

    @Test
    fun insumoExistente_seDevuelveYSeReenviaElToken() {
        servidor.expect(requestTo("http://catalogo:8082/insumos/1"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("Authorization", "Bearer tk123"))
            .andRespond(withSuccess("""{"id":1,"clave":"prod_x","nombre":"Crema","descripcion":"d"}""", MediaType.APPLICATION_JSON))
        assertEquals(InsumoDto(1, "Crema"), cliente.obtenerInsumo(1, "tk123"))
        servidor.verify()
    }

    @Test
    fun insumoInexistente_da404_devuelveNull() {
        servidor.expect(requestTo("http://catalogo:8082/insumos/9")).andRespond(withStatus(HttpStatus.NOT_FOUND))
        assertNull(cliente.obtenerInsumo(9, "tk"))
    }

    @Test
    fun catalogoCaido_da502SinFiltrarDetalles() {
        servidor.expect(requestTo("http://catalogo:8082/insumos/1")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR))
        val e = assertThrows<ApiException> { cliente.obtenerInsumo(1, "tk") }
        assertEquals(502, e.status.value())
        assertEquals("CATALOGO_NO_DISPONIBLE", e.codigo)
    }
}
