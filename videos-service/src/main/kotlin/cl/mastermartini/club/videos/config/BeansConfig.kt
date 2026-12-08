package cl.mastermartini.club.videos.config

import cl.mastermartini.club.videos.AlmacenEnDisco
import cl.mastermartini.club.videos.AlmacenVideos
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Paths
import java.time.Clock

@Configuration
class BeansConfig {
    @Bean fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun almacen(
        @Value("\${VIDEOS_RUTA:/data/videos}") ruta: String,
        @Value("\${VIDEOS_RESERVA_MB:2048}") reservaMb: Long
    ): AlmacenVideos = AlmacenEnDisco(Paths.get(ruta), reservaMb * 1024 * 1024)
}
