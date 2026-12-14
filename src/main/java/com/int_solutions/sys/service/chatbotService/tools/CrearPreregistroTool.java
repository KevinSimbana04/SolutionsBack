package com.int_solutions.sys.service.chatbotService.tools;

import com.int_solutions.sys.dto.chatbotDto.PreRegistrationCreateRequestDto;
import com.int_solutions.sys.entity.chatbot.ChatMessage;
import com.int_solutions.sys.entity.chatbot.ChatSenderTypeE;
import com.int_solutions.sys.entity.chatbot.ChatSession;
import com.int_solutions.sys.entity.chatbot.PreRegistrationTicket;
import com.int_solutions.sys.mapper.ChatbotMapper;
import com.int_solutions.sys.repository.ChatMessageRepository;
import com.int_solutions.sys.repository.ChatSessionRepository;
import com.int_solutions.sys.repository.PreRegistrationTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CrearPreregistroTool implements ChatbotTool {

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PreRegistrationTicketRepository ticketRepository;
    private final ChatbotMapper chatbotMapper;

    @Override
    public String getName() {
        return "crear_preregistro";
    }

    @Override
    public Map<String, Object> getDeclaration() {
        return Map.of(
                "name", getName(),
                "description", "Registra un ticket de pre-ingreso (TCK-YYYY-NNNN) para un equipo averiado cuando el cliente ha dado todos sus datos y los del equipo.",
                "parameters", Map.of(
                        "type", "OBJECT",
                        "properties", Map.of(
                                "nombreCliente", Map.of("type", "STRING", "description", "Nombre y apellido del cliente"),
                                "identificacionCliente", Map.of("type", "STRING", "description", "Cédula de 10 dígitos o RUC de 13 dígitos"),
                                "telefonoCliente", Map.of("type", "STRING", "description", "Teléfono celular de 10 dígitos"),
                                "correoCliente", Map.of("type", "STRING", "description", "Correo electrónico válido"),
                                "tipoEquipo", Map.of("type", "STRING", "description", "Tipo: Laptop, PC, Teléfono, Tablet, Impresora, etc."),
                                "marca", Map.of("type", "STRING", "description", "Marca del equipo"),
                                "modelo", Map.of("type", "STRING", "description", "Modelo del equipo"),
                                "fallaReportada", Map.of("type", "STRING", "description", "Descripción de la falla (mínimo 10 caracteres)"),
                                "accesorios", Map.of(
                                        "type", "STRING",
                                        "description", "Accesorios recomendados según la falla que el cliente confirmó llevar al taller (ej. cargador original, cable de poder). Si indicó que no llevará ninguno, enviar 'Ninguno'."
                                )
                        ),
                        "required", List.of(
                                "nombreCliente", "identificacionCliente", "telefonoCliente",
                                "correoCliente", "tipoEquipo", "marca", "modelo", "fallaReportada"
                        )
                )
        );
    }

    @Override
    @Transactional
    public Map<String, Object> execute(String codigoSesion, Map<String, Object> args) {
        ChatSession sesion = chatSessionRepository.findByCodigoSesion(codigoSesion)
                .orElseThrow(() -> new IllegalArgumentException("Sesión de chat no encontrada."));

        if (sesion.getTicketPreRegistro() != null) {
            throw new IllegalStateException("Esta sesión ya tiene un ticket generado ("
                    + sesion.getTicketPreRegistro().getCodigoTicket() + ").");
        }

        var dto = new PreRegistrationCreateRequestDto(
                obtenerTexto(args, "nombreCliente"),
                obtenerTexto(args, "identificacionCliente"),
                obtenerTexto(args, "telefonoCliente"),
                obtenerTexto(args, "correoCliente"),
                obtenerTexto(args, "tipoEquipo"),
                obtenerTexto(args, "marca"),
                obtenerTexto(args, "modelo"),
                obtenerTexto(args, "fallaReportada"),
                obtenerTexto(args, "accesorios")
        );

        String prefijo = "TCK-" + LocalDate.now().getYear() + "-";
        long correlativo = ticketRepository.countByCodigoTicketStartingWith(prefijo) + 1;
        String codigoTicket = prefijo + String.format("%04d", correlativo);

        PreRegistrationTicket ticket = chatbotMapper.toTicketEntity(dto, codigoTicket, sesion);
        PreRegistrationTicket guardado = ticketRepository.save(ticket);

        sesion.setFechaUltimoMensaje(LocalDateTime.now());
        chatSessionRepository.save(sesion);
        chatMessageRepository.save(ChatMessage.builder()
                .sesion(sesion)
                .remitente(ChatSenderTypeE.CHATBOT_IA)
                .contenido("¡Pre-registro completado! Tu código de ticket es " + codigoTicket
                        + ". Preséntalo en nuestro local para agilizar el ingreso de tu "
                        + guardado.getMarca() + " " + guardado.getModelo() + ".")
                .build());

        return Map.of(
                "ok", true,
                "codigoTicket", guardado.getCodigoTicket(),
                "equipo", guardado.getMarca() + " " + guardado.getModelo(),
                "mensaje", "¡Pre-registro completado! Tu código de ticket es " + guardado.getCodigoTicket()
                        + ". Preséntalo en nuestro local para agilizar el ingreso de tu "
                        + guardado.getMarca() + " " + guardado.getModelo() + "."
        );
    }
}