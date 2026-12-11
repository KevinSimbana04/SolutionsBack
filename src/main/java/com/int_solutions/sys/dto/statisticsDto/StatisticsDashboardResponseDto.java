package com.int_solutions.sys.dto.statisticsDto;

import java.time.LocalDate;

public record StatisticsDashboardResponseDto(
        LocalDate fechaInicio,
        LocalDate fechaFin,
        FinancialReportDto financiero,
        OperationalReportDto operativo
) {}