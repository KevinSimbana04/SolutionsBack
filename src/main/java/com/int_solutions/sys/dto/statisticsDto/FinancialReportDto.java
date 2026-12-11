package com.int_solutions.sys.dto.statisticsDto;

import java.math.BigDecimal;
import java.util.List;

public record FinancialReportDto(
        BigDecimal totalRecaudado,
        BigDecimal totalCuentasPorCobrar,
        List<MonthlyIncomeItemDto> ingresosMensuales
) {
    public record MonthlyIncomeItemDto(
            String periodo,
            String etiqueta,
            BigDecimal efectivo,
            BigDecimal transferencia,
            BigDecimal total
    ) {}
}