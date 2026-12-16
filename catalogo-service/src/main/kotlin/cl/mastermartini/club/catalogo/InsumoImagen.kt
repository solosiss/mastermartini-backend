package cl.mastermartini.club.catalogo

import cl.mastermartini.club.catalogo.dto.InsumoDto
import cl.mastermartini.club.catalogo.repos.InsumoRepository
import cl.mastermartini.club.common.ApiException
import cl.mastermartini.club.common.Claims
import cl.mastermartini.club.common.claims
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Service
class InsumoImagenService(private val insumos: InsumoRepository, private val jdbc: JdbcTemplate) {
    @Transactional
    fun guardar(c: Claims, id: Long, datos: ByteArray): InsumoDto {
        exigirAdmin(c)
        if (datos.size < 3 || datos[0] != 0xFF.toByte() || datos[1] != 0xD8.toByte() || datos[2] != 0xFF.toByte()) {
            throw datosInvalidos("La foto debe ser JPEG.")
        }
        if (datos.size > 1_000_000) throw datosInvalidos("La foto pesa más de 1 MB.")
        val i = insumos.findById(id).orElseThrow { noEncontrado() }
        jdbc.update("REPLACE INTO insumo_imagen (insumo_id, datos) VALUES (?, ?)", id, datos)
        // La marca de tiempo cambia la URL en la app, así no muestra la foto anterior desde su caché.
        i.imagenRecurso = "subida_${System.currentTimeMillis()}"
        i.imagenMediaId = null
        return insumos.save(i).aDto()
    }

    fun leer(id: Long): ByteArray =
        jdbc.query("SELECT datos FROM insumo_imagen WHERE insumo_id = ?", { rs, _ -> rs.getBytes(1) }, id).firstOrNull()
            ?: throw noEncontrado()
}

@RestController
@RequestMapping("/insumos/{id}/imagen")
class InsumoImagenController(private val imagenes: InsumoImagenService) {
    @GetMapping(produces = [MediaType.IMAGE_JPEG_VALUE])
    fun leer(@PathVariable id: Long): ByteArray = imagenes.leer(id)

    @PutMapping(consumes = [MediaType.IMAGE_JPEG_VALUE]) @PreAuthorize("hasRole('ADMIN')")
    fun guardar(a: Authentication, @PathVariable id: Long, @RequestBody datos: ByteArray): InsumoDto = imagenes.guardar(a.claims(), id, datos)
}
