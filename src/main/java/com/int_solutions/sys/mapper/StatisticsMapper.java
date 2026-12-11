package com.int_solutions.sys.mapper;

import com.int_solutions.sys.dto.statisticsDto.FinancialReportDto;
import com.int_solutions.sys.dto.statisticsDto.FinancialReportDto.MonthlyIncomeItemDto;
import com.int_solutions.sys.dto.statisticsDto.OperationalReportDto;
import com.int_solutions.sys.entity.user.Employee;
import com.int_solutions.sys.entity.workOrder.OrderStatusE;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Mapper(componentModel = "spring")
public interface StatisticsMapper {

    @Mapping(source = "totalRecaudado", target = "totalRecaudado")
    @Mapping(source = "totalCuentasPorCobrar", target = "totalCuentasPorCobrar")
    @Mapping(source = "ingresosMensuales", target = "ingresosMensuales")
    FinancialReportDto toFinancialReportDto(
            BigDecimal totalRecaudado,
            BigDecimal totalCuentasPorCobrar,
            List<MonthlyIncomeItemDto> ingresosMensuales
    );

    @Mapping(source = "tecnico.empleadoId", target = "tecnicoId")
    @Mapping(target = "nombreTecnico", expression = "java(tecnico.getNombres() + \" \" + tecnico.getApellidos())")
    @Mapping(source = "ordenesResueltas", target = "ordenesResueltas")
    @Mapping(source = "promedioDiasHabiles", target = "promedioDiasHabiles")
    OperationalReportDto.TechnicianResolutionDto toTechnicianResolutionDto(
            Employee tecnico,
            long ordenesResueltas,
            double promedioDiasHabiles
    );

    default List<MonthlyIncomeItemDto> toMonthlyIncomeList(
            Map<YearMonth, BigDecimal> efectivoPorMes,
            Map<YearMonth, BigDecimal> transferenciaPorMes
    ) {
        Set<YearMonth> meses = new TreeSet<>();
        meses.addAll(efectivoPorMes.keySet());
        meses.addAll(transferenciaPorMes.keySet());

        Locale esEc = Locale.forLanguageTag("es-EC");
        return meses.stream()
                .map(ym -> toMonthlyIncomeItem(
                        ym,
                        efectivoPorMes.getOrDefault(ym, BigDecimal.ZERO),
                        transferenciaPorMes.getOrDefault(ym, BigDecimal.ZERO),
                        esEc
                ))
                .toList();
    }

    default MonthlyIncomeItemDto toMonthlyIncomeItem(
            YearMonth ym,
            BigDecimal efectivo,
            BigDecimal transferencia,
            Locale locale
    ) {
        String mesNombre = ym.getMonth().getDisplayName(TextStyle.SHORT, locale);
        String etiqueta = mesNombre.substring(0, 1).toUpperCase()
                + mesNombre.substring(1) + " " + ym.getYear();

        return new MonthlyIncomeItemDto(
                ym.toString(),
                etiqueta,
                efectivo,
                transferencia,
                efectivo.add(transferencia)
        );
    }

    OperationalReportDto toOperationalReportDto(
            long totalOrdenes,
            long totalReparados,
            long totalSinReparacion,
            double tasaEquiposReparados,
            double tasaSinReparacion,
            double calificacionPromedio,
            long totalResenas,
            List<OperationalReportDto.OrderStatusCountDto> ordenesPorEstado,
            List<OperationalReportDto.TechnicianResolutionDto> tiemposPorTecnico,
            List<OperationalReportDto.EquipmentTypeCountDto> dispositivosMasIngresados
    );

    default List<OperationalReportDto.OrderStatusCountDto> toOrderStatusCountList(
            List<OrderStatusE> estados,
            Map<OrderStatusE, Long> conteoPorEstado
    ) {
        return estados.stream()
                .map(est -> new OperationalReportDto.OrderStatusCountDto(est.name(), conteoPorEstado.getOrDefault(est, 0L)))
                .toList();
    }

    default List<OperationalReportDto.EquipmentTypeCountDto> toEquipmentTypeCountList(Map<String, Long> conteoTipos) {
        return conteoTipos.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new OperationalReportDto.EquipmentTypeCountDto(e.getKey(), e.getValue()))
                .toList();
    }
}