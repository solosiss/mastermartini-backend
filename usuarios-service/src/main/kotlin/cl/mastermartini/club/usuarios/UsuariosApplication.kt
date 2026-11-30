package cl.mastermartini.club.usuarios

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.mastermartini.club.usuarios", "cl.mastermartini.club.common"])
class UsuariosApplication

fun main(args: Array<String>) {
    runApplication<UsuariosApplication>(*args)
}
