package cl.mastermartini.club.catalogo

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.mastermartini.club.catalogo", "cl.mastermartini.club.common"])
class CatalogoApplication

fun main(args: Array<String>) {
    runApplication<CatalogoApplication>(*args)
}
