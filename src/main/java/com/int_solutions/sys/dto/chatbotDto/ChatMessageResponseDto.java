package com.int_solutions.sys.dto.chatbotDto;

import java.time.LocalDateTime;

public record ChatMessageResponseDto(
        Long mensajeId,
        String remitente,
        String contenido,
        LocalDateTime fechaEnvio
) {
}
