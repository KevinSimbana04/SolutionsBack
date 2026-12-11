package com.int_solutions.sys.dto.statisticsDto;

import java.util.List;

public record OperationalReportDto(
        long totalOrdenes,
        long totalReparados,
        long totalSinReparacion,
        double tasaEquiposReparados,
        double tasaSinReparacion,
        double calificacionPromedio,
        long totalResenas,
        List<OrderStatusCountDto> ordenesPorEstado,
        List<TechnicianResolutionDto> tiemposPorTecnico,
        List<EquipmentTypeCountDto> dispositivosMasIngresados
) {
    public record OrderStatusCountDto(String estado, long cantidad) {}
    public record TechnicianResolutionDto(Long tecnicoId, String nombreTecnico, long ordenesResueltas, double promedioDiasHabiles) {}
    public record EquipmentTypeCountDto(String tipoEquipo, long cantidad) {}
}