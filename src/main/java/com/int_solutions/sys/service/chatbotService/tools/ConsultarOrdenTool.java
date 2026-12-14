package com.int_solutions.sys.service.chatbotService.tools;

import com.int_solutions.sys.entity.workOrder.Order;
import com.int_solutions.sys.mapper.ChatbotMapper;
import com.int_solutions.sys.repository.BudgetRepository;
import com.int_solutions.sys.repository.OrderRepository;
import com.int_solutions.sys.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;


@Component
@RequiredArgsConstructor
public class ConsultarOrdenTool implements ChatbotTool{
    private final OrderRepository orderRepository;
    private final BudgetRepository budgetRepository;
    private final PaymentRepository paymentRepository;
    private final ChatbotMapper chatbotMapper;

    @Override
    public String getName() {
        return "consultar_orden";
    }

    @Override
    public Map<String, Object> getDeclaration() {
        return Map.of(
                "name", getName(),
                "description", "Consulta el estado actual, fecha estimada de entrega y saldo pendiente de una orden de trabajo usando código de orden y cédula/RUC del cliente.",
                "parameters", Map.of(
                        "type", "OBJECT",
                        "properties", Map.of(
                                "codigoOrden", Map.of("type", "STRING", "description", "Código de la orden, ejemplo OT-2026-0001"),
                                "identificacion", Map.of("type", "STRING", "description", "Cédula (10 dígitos) o RUC (13 dígitos) del cliente")
                        ),
                        "required", List.of("codigoOrden", "identificacion")
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> execute(String codigoSesion, Map<String, Object> args) {
        String codigoOrden = obtenerTexto(args, "codigoOrden");
        String identificacion = obtenerTexto(args, "identificacion");

        if (codigoOrden.isBlank() || identificacion.isBlank()) {
            return Map.of(
                    "ok", false,
                    "error", "Debes proporcionar el código de orden (ej. OT-2026-0001) y tu cédula/RUC."
            );
        }

        Order orden = orderRepository.findByCodigoIgnoreCaseAndCliente_Identificacion(codigoOrden, identificacion)
                .orElse(null);

        if (orden == null) {
            return Map.of(
                    "ok", false,
                    "error", "No se encontró una orden con código " + codigoOrden + " asociada a la identificación " + identificacion + "."
            );
        }

        BigDecimal saldo = budgetRepository.findByOrdenTrabajo_OrdenId(orden.getOrdenId())
                .filter(b -> "APROBADO".equals(b.getEstadoPresupuesto()))
                .map(b -> {
                    BigDecimal abonado = paymentRepository.sumarTotalAbonadoActivo(orden.getOrdenId());
                    return b.getTotalPagar().subtract(abonado != null ? abonado : BigDecimal.ZERO);
                })
                .orElse(BigDecimal.ZERO)
                .max(BigDecimal.ZERO);

        var res = chatbotMapper.toOrderLookupDto(orden, saldo);

        Map<String, Object> respuesta = new java.util.LinkedHashMap<>();
        respuesta.put("ok", true);
        respuesta.put("codigoOrden", res.codigoOrden());
        respuesta.put("equipo", res.equipoResumen() != null ? res.equipoResumen() : "Equipo registrado");
        respuesta.put("estado", res.estadoOrden() != null ? res.estadoOrden() : "SIN_ESTADO");
        respuesta.put("fechaEstimadaEntrega",
                res.fechaEstimadaEntrega() != null ? res.fechaEstimadaEntrega().toString() : "Por confirmar");
        respuesta.put("saldoPendiente", res.saldoPendiente().toPlainString());
        return respuesta;
    }

}
