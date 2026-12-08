package cl.mastermartini.club.videos

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.mastermartini.club.videos", "cl.mastermartini.club.common"])
class VideosApplication

fun main(args: Array<String>) {
    runApplication<VideosApplication>(*args)
}
