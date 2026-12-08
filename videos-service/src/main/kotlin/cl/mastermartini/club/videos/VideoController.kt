package cl.mastermartini.club.videos

import cl.mastermartini.club.common.claims
import cl.mastermartini.club.videos.dto.VideoDto
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/videos")
class VideoController(private val videos: VideoService) {

    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE]) @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    fun subir(
        a: Authentication,
        @RequestParam leccionId: Long,
        @RequestParam("video") video: MultipartFile,
        @RequestParam("miniatura", required = false) miniatura: MultipartFile?
    ): VideoDto = videos.subir(a.claims(), leccionId, video, miniatura)

    @GetMapping fun listar(): List<VideoDto> = videos.listar()

    /** Spring responde 206 con el trozo pedido cuando el cliente manda "Range" (así adelanta ExoPlayer). */
    @GetMapping("/{leccionId}/archivo")
    fun archivo(@PathVariable leccionId: Long): ResponseEntity<Resource> =
        ResponseEntity.ok().contentType(MediaType.parseMediaType("video/mp4")).body(FileSystemResource(videos.archivo(leccionId)))

    @GetMapping("/{leccionId}/miniatura")
    fun miniatura(@PathVariable leccionId: Long): ResponseEntity<Resource> =
        ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(FileSystemResource(videos.miniatura(leccionId)))

    @DeleteMapping("/{leccionId}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    fun borrar(a: Authentication, @PathVariable leccionId: Long) = videos.borrar(a.claims(), leccionId)
}
