package com.int_solutions.sys.dto.chatbotDto;

import java.time.LocalDateTime;

public record ChatSessionSummaryDto(
        Long sesionId,
        String codigoSesion,
        String estado,
        boolean resueltoPorIa,
        String clienteNombre,
        String administrativoNombre,
        String codigoTicket,
        LocalDateTime fechaInicio,
        LocalDateTime fechaUltimoMensaje,
        int totalMensajes
) {
}
