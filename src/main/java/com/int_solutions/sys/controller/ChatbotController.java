package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.chatbotDto.*;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderResponseDto;
import com.int_solutions.sys.entity.chatbot.ChatSessionStatusE;
import com.int_solutions.sys.service.chatbotService.ChatSseService;
import com.int_solutions.sys.service.chatbotService.ChatbotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/chatbot")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;
    private final ChatSseService chatSseService;


    @PostMapping("/public/sesiones")
    public ResponseEntity<ChatSessionDetailDto> iniciarSesion() {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatbotService.iniciarSesion());
    }

    @GetMapping("/public/sesiones/{codigoSesion}")
    public ResponseEntity<ChatSessionDetailDto> obtenerSesionPublica(@PathVariable String codigoSesion) {
        return ResponseEntity.ok(chatbotService.obtenerSesionPublica(codigoSesion));
    }

    @PostMapping("/public/sesiones/{codigoSesion}/mensajes")
    public ResponseEntity<ChatMessageResponseDto> enviarMensajeCliente(
            @PathVariable String codigoSesion,
            @Valid @RequestBody ChatMessageRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatbotService.enviarMensajeCliente(codigoSesion, request));
    }

    @PostMapping("/public/consultar-orden")
    public ResponseEntity<ChatOrderLookupResponseDto> consultarOrdenRapida(
            @Valid @RequestBody ChatOrderLookupRequestDto request) {
        return ResponseEntity.ok(chatbotService.consultarOrdenRapida(request));
    }

    @PostMapping("/public/sesiones/{codigoSesion}/preregistro")
    public ResponseEntity<PreRegistrationTicketDto> registrarTicketPreRegistro(
            @PathVariable String codigoSesion,
            @Valid @RequestBody PreRegistrationCreateRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatbotService.registrarTicketPreRegistro(codigoSesion, request));
    }

    @PatchMapping("/public/sesiones/{codigoSesion}/transferir")
    public ResponseEntity<ChatSessionDetailDto> solicitarTransferenciaHumano(
            @PathVariable String codigoSesion,
            @RequestParam(required = false) String motivo) {
        return ResponseEntity.ok(chatbotService.solicitarTransferenciaHumano(codigoSesion, motivo));
    }

    @PatchMapping("/public/sesiones/{codigoSesion}/cerrar")
    public ResponseEntity<ChatSessionDetailDto> cerrarSesionPublica(@PathVariable String codigoSesion) {
        return ResponseEntity.ok(chatbotService.cerrarSesionPublica(codigoSesion));
    }

    @GetMapping(value = "/public/sesiones/{codigoSesion}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamSesionPublica(@PathVariable String codigoSesion) {
        return chatSseService.suscribirSesion(codigoSesion);
    }

    @GetMapping("/bandeja")
    @PreAuthorize("hasAuthority('CHATBOT_ATENDER') or hasRole('ADMINISTRATIVO')")
    public List<ChatSessionSummaryDto> listarBandejaAdministrativo() {
        return chatbotService.listarBandejaAdministrativo();
    }

    @GetMapping("/sesiones/{sesionId}")
    @PreAuthorize("hasAnyAuthority('CHATBOT_ATENDER', 'CHATBOT_SUPERVISAR') or hasAnyRole('ADMINISTRATIVO', 'ADMINISTRADOR')")
    public ResponseEntity<ChatSessionDetailDto> obtenerDetalleSesion(@PathVariable Long sesionId) {
        return ResponseEntity.ok(chatbotService.obtenerDetalleSesion(sesionId));
    }

    @PostMapping("/bandeja/{sesionId}/responder")
    @PreAuthorize("hasAuthority('CHATBOT_ATENDER') or hasRole('ADMINISTRATIVO')")
    public ResponseEntity<ChatMessageResponseDto> responderComoAdministrativo(
            @PathVariable Long sesionId,
            @Valid @RequestBody ChatMessageRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatbotService.responderComoAdministrativo(sesionId, request));
    }

    @GetMapping(value = "/bandeja/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAuthority('CHATBOT_ATENDER') or hasRole('ADMINISTRATIVO')")
    public SseEmitter streamBandeja() {
        return chatSseService.suscribirBandeja();
    }

    @GetMapping("/tickets/{codigoTicket}")
    @PreAuthorize("hasAuthority('CHATBOT_ATENDER') or hasRole('ADMINISTRATIVO')")
    public ResponseEntity<PreRegistrationTicketDto> buscarTicketPorCodigo(@PathVariable String codigoTicket) {
        return ResponseEntity.ok(chatbotService.buscarTicketPorCodigo(codigoTicket));
    }

    @PostMapping("/tickets/{codigoTicket}/convertir-orden")
    @PreAuthorize("hasAuthority('CHATBOT_ATENDER') or hasRole('ADMINISTRATIVO')")
    public ResponseEntity<OrderResponseDto> convertirTicketAOrden(
            @PathVariable String codigoTicket,
            @Valid @RequestBody ConvertTicketToOrderRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatbotService.convertirTicketAOrden(codigoTicket, request));
    }

    @PatchMapping("/bandeja/{sesionId}/cerrar")
    @PreAuthorize("hasAuthority('CHATBOT_ATENDER') or hasRole('ADMINISTRATIVO')")
    public ResponseEntity<ChatSessionDetailDto> cerrarSesion(@PathVariable Long sesionId) {
        return ResponseEntity.ok(chatbotService.cerrarSesion(sesionId));
    }

    // =========================================================================
    // HU-020: SUPERVISIÓN Y MÉTRICAS DE IA (ADMINISTRADOR)
    // =========================================================================

    @GetMapping("/admin/sesiones")
    @PreAuthorize("hasAuthority('CHATBOT_SUPERVISAR') or hasRole('ADMINISTRADOR')")
    public ResponseEntity<ChatMetricsDashboardDto> consultarSupervisionAdmin(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) ChatSessionStatusE estado,
            @RequestParam(required = false) String busqueda) {
        ChatSessionFilterDto filtro = new ChatSessionFilterDto(fechaInicio, fechaFin, estado, busqueda);
        return ResponseEntity.ok(chatbotService.consultarSupervisionAdmin(filtro));
    }
}