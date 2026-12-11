package com.int_solutions.sys.service.statisticService;

import com.int_solutions.sys.dto.statisticsDto.StatisticsDashboardResponseDto;
import java.time.LocalDate;

public interface StatisticsService {
    StatisticsDashboardResponseDto obtenerDashboard(LocalDate fechaInicio, LocalDate fechaFin, String periodo);
}