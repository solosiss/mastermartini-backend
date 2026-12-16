package cl.mastermartini.club.usuarios

import cl.mastermartini.club.common.ApiException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

@Component
class CorreoCodigos(
    private val sender: JavaMailSender,
    @Value("\${MAIL_USERNAME:}") private val remitente: String
) {
    fun enviar(email: String, codigo: String) {
        val mensaje = SimpleMailMessage().apply {
            from = remitente
            setTo(email)
            subject = "Tu código de Club Master Martini"
            text = "Tu código para cambiar la contraseña es: $codigo\n\nVence en 15 minutos. Si no lo pediste, ignora este correo."
        }
        try {
            sender.send(mensaje)
        } catch (e: MailException) {
            LoggerFactory.getLogger(javaClass).error("No se pudo enviar el código de recuperación", e)
            throw ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CORREO_NO_ENVIADO", "No se pudo enviar el correo. Inténtalo de nuevo.")
        }
    }
}
