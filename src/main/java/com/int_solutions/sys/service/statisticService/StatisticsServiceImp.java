package com.int_solutions.sys.service.statisticService;

import com.int_solutions.sys.dto.statisticsDto.StatisticsDashboardResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsServiceImp implements StatisticsService {

    private final FinancialStatisticsService financialStatisticsService;
    private final OperationalStatisticsService operationalStatisticsService;

    @Override
    public StatisticsDashboardResponseDto obtenerDashboard(LocalDate fechaInicio, LocalDate fechaFin, String periodo) {
        LocalDate hoy = LocalDate.now();
        LocalDate inicio = fechaInicio;
        LocalDate fin = fechaFin;

        if (inicio == null || fin == null) {
            fin = hoy;
            String p = periodo != null ? periodo.trim().toUpperCase() : "MES";
            inicio = switch (p) {
                case "SEMANA" -> hoy.minusWeeks(1);
                case "TRIMESTRE" -> hoy.minusMonths(3);
                case "ANIO" -> hoy.minusYears(1);
                default -> hoy.minusMonths(1);
            };
        }

        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }

        return new StatisticsDashboardResponseDto(
                inicio,
                fin,
                financialStatisticsService.obtenerReporteFinanciero(inicio, fin),
                operationalStatisticsService.obtenerReporteOperativo(inicio, fin)
        );
    }
}