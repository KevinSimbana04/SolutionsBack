package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.statisticsDto.StatisticsDashboardResponseDto;
import com.int_solutions.sys.service.statisticService.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/estadisticas")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping
    @PreAuthorize("hasAuthority('ESTADISTICAS_CONSULTAR') or hasRole('ADMINISTRADOR')")
    public ResponseEntity<StatisticsDashboardResponseDto> obtenerEstadisticas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false, defaultValue = "MES") String periodo) {
        return ResponseEntity.ok(statisticsService.obtenerDashboard(fechaInicio, fechaFin, periodo));
    }
}
