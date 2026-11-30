package cl.mastermartini.club.pedidos

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.mastermartini.club.pedidos", "cl.mastermartini.club.common"])
class PedidosApplication

fun main(args: Array<String>) {
    runApplication<PedidosApplication>(*args)
}
