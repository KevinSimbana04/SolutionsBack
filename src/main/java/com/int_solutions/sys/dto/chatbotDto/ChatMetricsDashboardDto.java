package com.int_solutions.sys.dto.chatbotDto;

import java.util.List;

public record ChatMetricsDashboardDto(
        long totalSesiones,
        long resueltasPorIa,
        long transferidasAHumano,
        double tasaResolucionIa,
        double tasaTransferencia,
        List<ChatSessionSummaryDto> sesiones
) {
}
