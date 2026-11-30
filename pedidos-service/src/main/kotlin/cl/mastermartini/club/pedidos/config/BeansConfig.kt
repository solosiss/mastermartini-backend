package cl.mastermartini.club.pedidos.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class BeansConfig {
    @Bean fun clock(): Clock = Clock.systemUTC()
}
