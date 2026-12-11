package com.int_solutions.sys.service.statisticService;

import com.int_solutions.sys.dto.statisticsDto.FinancialReportDto;
import com.int_solutions.sys.entity.budget.Budget;
import com.int_solutions.sys.entity.payment.Payment;
import com.int_solutions.sys.entity.payment.PaymentMethodE;
import com.int_solutions.sys.entity.payment.PaymentStatusE;
import com.int_solutions.sys.entity.workOrder.Order;
import com.int_solutions.sys.entity.workOrder.OrderStatusE;
import com.int_solutions.sys.mapper.StatisticsMapper;
import com.int_solutions.sys.repository.BudgetRepository;
import com.int_solutions.sys.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FinancialStatisticServiceImp implements FinancialStatisticsService {

    private final PaymentRepository paymentRepository;
    private final BudgetRepository budgetRepository;
    private final StatisticsMapper statisticsMapper;

    @Override
    public FinancialReportDto obtenerReporteFinanciero(LocalDate inicio, LocalDate fin) {
        Specification<Payment> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("estadoPago"), PaymentStatusE.ACTIVO),
                cb.between(root.get("fechaPago"), inicio.atStartOfDay(), fin.atTime(LocalTime.MAX))
        );

        List<Payment> pagosActivos = paymentRepository.findAll(
                spec, Sort.by(Sort.Direction.ASC, "fechaPago")
        );

        BigDecimal totalRecaudado = pagosActivos.stream()
                .map(Payment::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCuentasPorCobrar = calcularCuentasPorCobrar(inicio, fin);

        Map<YearMonth, BigDecimal> efectivoPorMes = new TreeMap<>();
        Map<YearMonth, BigDecimal> transferenciaPorMes = new TreeMap<>();
        for (Payment p : pagosActivos) {
            YearMonth ym = YearMonth.from(p.getFechaPago());
            if (p.getMetodoPago() == PaymentMethodE.EFECTIVO) {
                efectivoPorMes.merge(ym, p.getMonto(), BigDecimal::add);
            } else if (p.getMetodoPago() == PaymentMethodE.TRANSFERENCIA) {
                transferenciaPorMes.merge(ym, p.getMonto(), BigDecimal::add);
            }
        }

        var ingresosMensuales = statisticsMapper.toMonthlyIncomeList(efectivoPorMes, transferenciaPorMes);
        return statisticsMapper.toFinancialReportDto(totalRecaudado, totalCuentasPorCobrar, ingresosMensuales);
    }

    private BigDecimal calcularCuentasPorCobrar(LocalDate inicio, LocalDate fin) {
        BigDecimal total = BigDecimal.ZERO;
        for (Budget b : budgetRepository.findByEstadoPresupuesto("APROBADO")) {
            Order o = b.getOrdenTrabajo();
            if (o.getEstadoOrden().getTipoEstado() == OrderStatusE.CANCELADO) continue;
            if (o.getFechaCreacion().isBefore(inicio) || o.getFechaCreacion().isAfter(fin)) continue;

            BigDecimal abonado = paymentRepository.sumarTotalAbonadoActivo(o.getOrdenId());
            BigDecimal saldo = b.getTotalPagar().subtract(abonado != null ? abonado : BigDecimal.ZERO);
            if (saldo.compareTo(BigDecimal.ZERO) > 0) {
                total = total.add(saldo);
            }
        }
        return total;
    }

}