package com.int_solutions.sys.dto.chatbotDto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ChatOrderLookupResponseDto(
        String codigoOrden,
        String equipoResumen,
        String estadoOrden,
        LocalDate fechaEstimadaEntrega,
        BigDecimal saldoPendiente
) {
}
