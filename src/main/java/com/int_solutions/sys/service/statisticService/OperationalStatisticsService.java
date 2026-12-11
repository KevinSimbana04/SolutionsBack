package com.int_solutions.sys.service.statisticService;

import com.int_solutions.sys.dto.statisticsDto.OperationalReportDto;
import java.time.LocalDate;

public interface OperationalStatisticsService {
    OperationalReportDto obtenerReporteOperativo(LocalDate inicio, LocalDate fin);
}