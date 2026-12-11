package com.int_solutions.sys.service.statisticService;

import com.int_solutions.sys.dto.statisticsDto.OperationalReportDto;
import com.int_solutions.sys.dto.statisticsDto.OperationalReportDto.*;
import com.int_solutions.sys.entity.repair.Repair;
import com.int_solutions.sys.entity.review.Review;
import com.int_solutions.sys.entity.workOrder.Order;
import com.int_solutions.sys.entity.workOrder.OrderStatusE;
import com.int_solutions.sys.mapper.StatisticsMapper;
import com.int_solutions.sys.repository.OrderRepository;
import com.int_solutions.sys.repository.RepairRepository;
import com.int_solutions.sys.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OperationalStatisticsServiceImp implements OperationalStatisticsService {

    private final OrderRepository orderRepository;
    private final RepairRepository repairRepository;
    private final ReviewRepository reviewRepository;
    private final StatisticsMapper statisticsMapper;

    private static final List<OrderStatusE> ESTADOS_OPERATIVOS = List.of(
            OrderStatusE.EN_DIAGNOSTICO,
            OrderStatusE.EN_REPARACION,
            OrderStatusE.EN_PRUEBAS,
            OrderStatusE.LISTO_PARA_ENTREGA,
            OrderStatusE.ENTREGADO,
            OrderStatusE.SIN_REPARACION
    );

    @Override
    public OperationalReportDto obtenerReporteOperativo(LocalDate inicio, LocalDate fin) {
        List<Order> ordenes = orderRepository.findByFechaCreacionBetween(inicio, fin);
        long totalOrdenes = ordenes.size();

        Map<OrderStatusE, Long> conteoPorEstado = ordenes.stream()
                .collect(Collectors.groupingBy(o -> o.getEstadoOrden().getTipoEstado(), Collectors.counting()));

        List<OrderStatusCountDto> ordenesPorEstado =
                statisticsMapper.toOrderStatusCountList(ESTADOS_OPERATIVOS, conteoPorEstado);

        long totalReparados = conteoPorEstado.getOrDefault(OrderStatusE.LISTO_PARA_ENTREGA, 0L)
                + conteoPorEstado.getOrDefault(OrderStatusE.ENTREGADO, 0L);
        long totalSinReparacion = conteoPorEstado.getOrDefault(OrderStatusE.SIN_REPARACION, 0L);

        double tasaReparados = totalOrdenes > 0 ? redondear((totalReparados * 100.0) / totalOrdenes) : 0.0;
        double tasaSinReparacion = totalOrdenes > 0 ? redondear((totalSinReparacion * 100.0) / totalOrdenes) : 0.0;

        List<Repair> reparacionesOk = repairRepository.findByResultadoPruebaAndFechaFinBetween(
                "PRUEBAS_SATISFACTORIAS", inicio.atStartOfDay(), fin.atTime(LocalTime.MAX)
        );
        List<TechnicianResolutionDto> tiemposPorTecnico = calcularTiemposPorTecnico(reparacionesOk);

        Map<String, Long> conteoPorTipo = ordenes.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getEquipo().getTipoEquipo().getNombreEquipo().name(),
                        Collectors.counting()
                ));
        List<EquipmentTypeCountDto> dispositivosMasIngresados =
                statisticsMapper.toEquipmentTypeCountList(conteoPorTipo);

        List<Review> resenas = reviewRepository.findByFechaCreacionBetween(
                inicio.atStartOfDay(), fin.atTime(LocalTime.MAX)
        );
        double calificacionPromedio = resenas.isEmpty()
                ? 0.0
                : redondear(resenas.stream().mapToInt(Review::getCalificacion).average().orElse(0.0));

        return statisticsMapper.toOperationalReportDto(
                totalOrdenes,
                totalReparados,
                totalSinReparacion,
                tasaReparados,
                tasaSinReparacion,
                calificacionPromedio,
                resenas.size(),
                ordenesPorEstado,
                tiemposPorTecnico,
                dispositivosMasIngresados
        );
    }

    private List<TechnicianResolutionDto> calcularTiemposPorTecnico(List<Repair> reparacionesOk) {
        return reparacionesOk.stream()
                .collect(Collectors.groupingBy(r -> r.getTecnico().getEmpleadoId()))
                .entrySet().stream()
                .map(entry -> {
                    List<Repair> lista = entry.getValue();
                    var tec = lista.get(0).getTecnico();
                    double promedioDias = lista.stream()
                            .mapToLong(r -> calcularDiasHabiles(
                                    r.getOrdenTrabajo().getFechaCreacion(),
                                    r.getFechaFin().toLocalDate()
                            ))
                            .average()
                            .orElse(0.0);
                    return statisticsMapper.toTechnicianResolutionDto(tec, lista.size(), redondear(promedioDias));
                })
                .sorted(Comparator.comparingDouble(TechnicianResolutionDto::promedioDiasHabiles))
                .toList();
    }

    private long calcularDiasHabiles(LocalDate inicio, LocalDate fin) {
        if (fin.isBefore(inicio)) return 0L;
        long dias = 0L;
        LocalDate cursor = inicio;
        while (!cursor.isAfter(fin)) {
            DayOfWeek dow = cursor.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) dias++;
            cursor = cursor.plusDays(1);
        }
        return dias;
    }

    private double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}