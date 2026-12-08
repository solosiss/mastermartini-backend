package cl.mastermartini.club.videos.repos

import cl.mastermartini.club.videos.entidades.Video
import org.springframework.data.jpa.repository.JpaRepository

interface VideoRepository : JpaRepository<Video, Long> {
    fun findByLeccionId(leccionId: Long): Video?
    fun existsByLeccionId(leccionId: Long): Boolean
    fun findAllByOrderByLeccionId(): List<Video>
}
