package com.int_solutions.sys.dto.chatbotDto;

import java.time.LocalDateTime;
import java.util.List;

public record ChatSessionDetailDto(
        Long sesionId,
        String codigoSesion,
        String estado,
        boolean resueltoPorIa,
        String motivoTransferencia,
        String clienteNombre,
        String administrativoNombre,
        LocalDateTime fechaInicio,
        LocalDateTime fechaTransferencia,
        LocalDateTime fechaCierre,
        PreRegistrationTicketDto ticket,
        List<ChatMessageResponseDto> mensajes
) {
}
