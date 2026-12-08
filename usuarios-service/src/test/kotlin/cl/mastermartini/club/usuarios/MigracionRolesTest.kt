package cl.mastermartini.club.usuarios

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigracionRolesTest {
    private val sql = checkNotNull(javaClass.getResource("/db/migration/V2__roles_admin_cliente.sql")).readText()
        .lineSequence().filterNot { it.trimStart().startsWith("--") }.joinToString("\n")

    @Test
    fun losAntiguosPasanACliente_antesDeQueComercialPaseAAdmin() {
        val aCliente = sql.indexOf("SET rol = 'CLIENTE'")
        val aAdmin = sql.indexOf("SET rol = 'ADMIN'")
        assertTrue(aCliente >= 0 && aAdmin > aCliente) { "CLIENTE debe ir antes que ADMIN" }
    }

    @Test
    fun noQuedaNingunRolAntiguoSinMigrar() {
        listOf("ADMIN", "ENCARGADO", "EMPLEADO").forEach { assertTrue(sql.contains("'$it'")) }
        assertTrue(sql.contains("rol = 'COMERCIAL'"))
    }
}
