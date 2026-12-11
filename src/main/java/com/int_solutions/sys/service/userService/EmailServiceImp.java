package com.int_solutions.sys.service.userService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImp implements EmailService {
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String remitente;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    private final RestClient restClient = RestClient.create();

    @Value("${spring.brevo.sender-email}")
    private String remitenteB;

    @Value("${brevo.api-key}")
    private String brevoApiKey;


    @Override
    @Async
    public void enviarActivacion(
            String destinatario, String nombreCompleto,
            String userName, String password, String tokenActivacion, String tipoUsuario) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitente, "INT-SOLUTIONS Soporte Técnico");
            helper.setTo(destinatario);
            helper.setSubject("Bienvenido a INT-SOLUTIONS - Activación de Cuenta y Credenciales");

            String urlActivacion = UriComponentsBuilder.fromUriString(frontendUrl)
                    .path("/activar-cuenta")
                    .queryParam("token", tokenActivacion)
                    .build()
                    .encode()
                    .toUriString();

            String contenidoHtml = """
            <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; border: 1px solid #e0e0e0; border-radius: 8px; overflow: hidden;">
                <div style="background-color: #4992BF; color: #ffffff; padding: 20px; text-align: center;">
                    <h2 style="margin: 0;">INT-SOLUTIONS</h2>
                    <p style="margin: 5px 0 0 0; font-size: 14px;">Soluciones Inteligentes en Tecnología</p>
                </div>
                <div style="padding: 25px; color: #333333; line-height: 1.6;">
                    <p>Estimado(a) <strong>%s</strong>,</p>
                    <p>Se ha creado exitosamente su cuenta de <strong>%s</strong> en la plataforma de INT-SOLUTIONS.</p>
                    <div style="background-color: #f8f9fa; border-left: 4px solid #4992BF; padding: 15px; margin: 20px 0;">
                        <p style="margin: 0 0 8px 0;"><strong>Usuario / Identificación:</strong> %s</p>
                        <p style="margin: 0;"><strong>Contraseña temporal:</strong> <code style="background: #e9ecef; padding: 3px 6px; border-radius: 4px; font-size: 15px;">%s</code></p>
                    </div>
                    <p>Para activar su cuenta y habilitar el acceso al sistema, por favor haga clic en el siguiente botón:</p>
                    <div style="text-align: center; margin: 25px 0;">
                        <a href="%s" style="background-color: #4992BF; color: #ffffff; padding: 12px 25px; text-decoration: none; border-radius: 5px; font-weight: bold; display: inline-block;">Activar Cuenta</a>
                    </div>
                    <p style="font-size: 13px; color: #666666; background-color: #fff3cd; border: 1px solid #ffeeba; border-radius: 4px; padding: 10px;">
                        <strong>Importante:</strong> Al activar su cuenta, ingrese a la plataforma con su usuario y contraseña temporal. Por políticas de seguridad, en su primer inicio de sesión el sistema le solicitará actualizar obligatoriamente su contraseña.
                    </p>
                </div>
            </div>
        """.formatted(nombreCompleto, tipoUsuario, userName, password, urlActivacion);

            helper.setText(contenidoHtml, true);
            mailSender.send(mensaje);
            log.info("Correo de activación y credenciales temporales enviado exitosamente a: {}", destinatario);
        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            log.error("Error al enviar el correo de activación a {}: {}", destinatario, e.getMessage());
        }
    }


    @Override
    @Async
    public void enviarActivacionBrevo( String destinatario, String nombreCompleto,
                                       String userName, String password, String tokenActivacion, String tipoUsuario){
            try {
                String urlActivacion = UriComponentsBuilder.fromUriString(frontendUrl)
                        .path("/activar-cuenta")
                        .queryParam("token", tokenActivacion)
                        .build()
                        .encode()
                        .toUriString();

                String contenidoHtml = """
            <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; border: 1px solid #e0e0e0; border-radius: 8px; overflow: hidden;">
                <div style="background-color: #4992BF; color: #ffffff; padding: 20px; text-align: center;">
                    <h2 style="margin: 0;">INT-SOLUTIONS</h2>
                    <p style="margin: 5px 0 0 0; font-size: 14px;">Soluciones Inteligentes en Tecnología</p>
                </div>
                <div style="padding: 25px; color: #333333; line-height: 1.6;">
                    <p>Estimado(a) <strong>%s</strong>,</p>
                    <p>Se ha creado exitosamente su cuenta de <strong>%s</strong> en la plataforma de INT-SOLUTIONS.</p>
                    <div style="background-color: #f8f9fa; border-left: 4px solid #4992BF; padding: 15px; margin: 20px 0;">
                        <p style="margin: 0 0 8px 0;"><strong>Usuario / Identificación:</strong> %s</p>
                        <p style="margin: 0;"><strong>Contraseña temporal:</strong> <code style="background: #e9ecef; padding: 3px 6px; border-radius: 4px; font-size: 15px;">%s</code></p>
                    </div>
                    <p>Para activar su cuenta y habilitar el acceso al sistema, por favor haga clic en el siguiente botón:</p>
                    <div style="text-align: center; margin: 25px 0;">
                        <a href="%s" style="background-color: #4992BF; color: #ffffff; padding: 12px 25px; text-decoration: none; border-radius: 5px; font-weight: bold; display: inline-block;">Activar Cuenta</a>
                    </div>
                    <p style="font-size: 13px; color: #666666; background-color: #fff3cd; border: 1px solid #ffeeba; border-radius: 4px; padding: 10px;">
                        <strong>Importante:</strong> Al activar su cuenta, ingrese a la plataforma con su usuario y contraseña temporal. Por políticas de seguridad, en su primer inicio de sesión el sistema le solicitará actualizar obligatoriamente su contraseña.
                    </p>
                </div>
            </div>
            """.formatted(nombreCompleto, tipoUsuario, userName, password, urlActivacion);

                Map<String, Object> body = Map.of(
                        "sender", Map.of(
                                "name", "INT-SOLUTIONS Soporte Técnico",
                                "email", remitenteB
                        ),
                        "to", List.of(
                                Map.of("email", destinatario, "name", nombreCompleto)
                        ),
                        "subject", "Bienvenido a INT-SOLUTIONS - Activación de Cuenta",
                        "htmlContent", contenidoHtml
                );

                restClient.post()
                        .uri("https://api.brevo.com/v3/smtp/email")
                        .header("api-key", brevoApiKey)
                        .header("accept", "application/json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .toBodilessEntity();

                log.info("Correo de activación y credenciales temporales enviado exitosamente a: {}", destinatario);
            } catch (Exception e) {
                log.error("Error al enviar el correo de activación a {}: {}", destinatario, e.getMessage());
            }
    }

    @Override
    @Async
    public void enviarRecuperacionContrasena(String destinatario, String nombreUsuario, String token) {
        try {
            String enlace = frontendUrl + "/restablecer-contrasena?token=" + token;
            String html = """
                    <div style="font-family: Arial, sans-serif; padding: 20px;">
                        <h2 style="color: #116EBF;">INT-SOLUTIONS — Recuperación de Contraseña</h2>
                        <p>Hola <strong>%s</strong>, recibimos una solicitud para restablecer tu contraseña.</p>
                        <p>Haz clic en el siguiente botón (válido por <strong>15 minutos</strong> y de un solo uso):</p>
                        <p><a href="%s" style="background:#116EBF;color:#fff;padding:10px 18px;border-radius:6px;text-decoration:none;display:inline-block;">Restablecer contraseña</a></p>
                        <p style="font-size:12px;color:#666;">Si no solicitaste este cambio, ignora este mensaje.</p>
                    </div>
                    """.formatted(nombreUsuario, enlace);
            enviarCorreoBrevo(destinatario, nombreUsuario, "Recuperación de contraseña - INT-SOLUTIONS", html);
        } catch (Exception e) {
            log.error("Error enviando correo de recuperación a {}: {}", destinatario, e.getMessage());
        }
    }

    @Override
    @Async
    public void enviarNotificacionCambioClave(String destinatario, String nombreUsuario) {
        try {
            String html = """
                    <div style="font-family: Arial, sans-serif; padding: 20px;">
                        <h2 style="color: #116EBF;">INT-SOLUTIONS — Actualización de Seguridad</h2>
                        <p>Hola <strong>%s</strong>, tu contraseña ha sido actualizada exitosamente el %s.</p>
                    </div>
                    """.formatted(nombreUsuario, java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            enviarCorreoBrevo(destinatario, nombreUsuario, "Contraseña actualizada - INT-SOLUTIONS", html);
        } catch (Exception e) {
            log.error("Error enviando notificación de cambio de clave a {}: {}", destinatario, e.getMessage());
        }
    }

    private void enviarCorreoBrevo(String destinatario, String nombre, String asunto, String html) {
        Map<String, Object> body = Map.of(
                "sender", Map.of("name", "INT-SOLUTIONS Soporte Técnico", "email", remitenteB),
                "to", List.of(Map.of("email", destinatario, "name", nombre)),
                "subject", asunto,
                "htmlContent", html
        );
        restClient.post()
                .uri("https://api.brevo.com/v3/smtp/email")
                .header("api-key", brevoApiKey)
                .header("accept", "application/json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
