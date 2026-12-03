package com.example.movilidadmdq.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Manda mails a través del puente de Gmail (scripts/mail-webhook.gs, un Apps
 * Script publicado con la cuenta de Ciro). Así no hace falta un servicio pago
 * de mails ni una dependencia nueva: es un POST con el destinatario y el texto.
 */
@Service
@Slf4j
public class MailService
{
    private final RestClient restClient = RestClient.create();

    @Value("${app.mail.webhook-url:}")
    private String webhookUrl;

    @Value("${app.mail.webhook-secret:}")
    private String webhookSecret;

    /**
     * Si el envío falla, solo queda en el log: a quien pidió el mail no se le
     * cuenta nada, para no revelar si el correo tiene cuenta.
     */
    public void enviar(String para, String asunto, String texto)
    {
        if (webhookUrl.isBlank())
        {
            // En local no hay puente: el texto queda en el log para poder probar el enlace.
            log.warn("Sin MAIL_WEBHOOK_URL, no se manda el mail a {}:\n{}", para, texto);
            return;
        }
        try
        {
            // Apps Script contesta 302 después de mandar el mail: no seguimos la redirección y lo contamos como enviado.
            restClient.post().uri(webhookUrl)
                    .body(Map.of("secret", webhookSecret, "to", para, "subject", asunto, "text", texto))
                    .retrieve().toBodilessEntity();
        }
        catch (Exception e)
        {
            log.error("No se pudo mandar el mail a {}: {}", para, e.getMessage());
        }
    }
}
