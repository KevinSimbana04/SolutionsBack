package com.int_solutions.sys.service.statisticService;

import com.int_solutions.sys.dto.statisticsDto.FinancialReportDto;
import java.time.LocalDate;

public interface FinancialStatisticsService {
    FinancialReportDto obtenerReporteFinanciero(LocalDate inicio, LocalDate fin);
}
