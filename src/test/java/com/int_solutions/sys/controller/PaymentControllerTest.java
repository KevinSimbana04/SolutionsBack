package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.filterDto.PaymentFilterDto;
import com.int_solutions.sys.dto.paymentDto.ClientPaymentStateDto;
import com.int_solutions.sys.dto.paymentDto.OrderBalanceSummaryDto;
import com.int_solutions.sys.dto.paymentDto.PaymentCancelRequestDto;
import com.int_solutions.sys.dto.paymentDto.PaymentCreateRequestDto;
import com.int_solutions.sys.dto.paymentDto.PaymentDashboardResponseDto;
import com.int_solutions.sys.dto.paymentDto.PaymentTransactionResponseDto;
import com.int_solutions.sys.entity.payment.PaymentMethodE;
import com.int_solutions.sys.entity.workOrder.OrderStatusE;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.paymentService.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void consultarCobrosAdminPassesFiltersToService() throws Exception {
        when(paymentService.consultarCobrosAdmin(org.mockito.ArgumentMatchers.any(PaymentFilterDto.class)))
                .thenReturn(paymentDashboard());

        mockMvc.perform(get("/pagos/admin")
                        .param("fechaInicio", "2026-01-01")
                        .param("fechaFin", "2026-12-31")
                        .param("metodoPago", "TRANSFERENCIA")
                        .param("estadoOrden", "EN_REPARACION")
                        .param("estadoFinanciero", "PAGO_PARCIAL")
                        .param("busqueda", "Ana"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecaudado").value(25.0))
                .andExpect(jsonPath("$.ordenes[0].ordenId").value(10));

        verify(paymentService).consultarCobrosAdmin(argThat(filter ->
                LocalDate.of(2026, 1, 1).equals(filter.fechaInicio())
                        && LocalDate.of(2026, 12, 31).equals(filter.fechaFin())
                        && filter.metodoPago() == PaymentMethodE.TRANSFERENCIA
                        && filter.estadoOrden() == OrderStatusE.EN_REPARACION
                        && "PAGO_PARCIAL".equals(filter.estadoFinanciero())
                        && "Ana".equals(filter.busqueda())));
    }

    @Test
    void consultarCobrosAdminReturnsInformationalMessageWhenThereAreNoMovements() throws Exception {
        when(paymentService.consultarCobrosAdmin(org.mockito.ArgumentMatchers.any(PaymentFilterDto.class)))
                .thenReturn(new PaymentDashboardResponseDto(
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        0,
                        List.of(),
                        "No se registran movimientos de cobro ni saldos pendientes en el periodo seleccionado."));

        mockMvc.perform(get("/pagos/admin"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecaudado").value(0))
                .andExpect(jsonPath("$.totalSaldosPendientes").value(0))
                .andExpect(jsonPath("$.ordenes").isEmpty())
                .andExpect(jsonPath("$.mensajeInformativo").value(
                        "No se registran movimientos de cobro ni saldos pendientes en el periodo seleccionado."));
    }

    @Test
    void consultarCobrosAdminRejectsInvalidDateParameter() throws Exception {
        mockMvc.perform(get("/pagos/admin")
                        .param("fechaInicio", "01-01-2026"))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "El parámetro 'fechaInicio' tiene un formato o valor inválido."));

        verifyNoInteractions(paymentService);
    }

    @Test
    void registrarPagoReturnsCreatedTransaction() throws Exception {
        when(paymentService.registrarPago(eq(10L), org.mockito.ArgumentMatchers.any(PaymentCreateRequestDto.class)))
                .thenReturn(paymentTransaction());

        mockMvc.perform(post("/pagos/ordenes/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "monto": 25.00,
                                  "metodoPago": "TRANSFERENCIA",
                                  "referenciaBancaria": "REF-12345",
                                  "observaciones": "Abono inicial"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pagoId").value(20))
                .andExpect(jsonPath("$.monto").value(25.0))
                .andExpect(jsonPath("$.metodoPago").value("TRANSFERENCIA"));

        verify(paymentService).registrarPago(eq(10L), argThat(request ->
                request.getMonto().compareTo(new BigDecimal("25.00")) == 0
                        && request.getMetodoPago() == PaymentMethodE.TRANSFERENCIA
                        && "REF-12345".equals(request.getReferenciaBancaria())));
    }

    @Test
    void registrarPagoEfectivoDoesNotRequireBankReference() throws Exception {
        when(paymentService.registrarPago(eq(10L), org.mockito.ArgumentMatchers.any(PaymentCreateRequestDto.class)))
                .thenReturn(new PaymentTransactionResponseDto(
                        21L,
                        "REC-21",
                        new BigDecimal("25.00"),
                        "EFECTIVO",
                        null,
                        null,
                        null,
                        "ACTIVO",
                        null,
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        null,
                        "admin"));

        mockMvc.perform(post("/pagos/ordenes/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "monto": 25.00,
                                  "metodoPago": "EFECTIVO"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.metodoPago").value("EFECTIVO"));

        verify(paymentService).registrarPago(eq(10L), argThat(request ->
                request.getMetodoPago() == PaymentMethodE.EFECTIVO
                        && request.getReferenciaBancaria() == null));
    }

    @Test
    void registrarPagoRejectsBankReferenceLongerThanThirtyCharacters() throws Exception {
        String referencia = "R".repeat(31);

        mockMvc.perform(post("/pagos/ordenes/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "monto": 25.00,
                                  "metodoPago": "TRANSFERENCIA",
                                  "referenciaBancaria": "%s"
                                }
                                """.formatted(referencia)))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.referenciaBancaria").exists());

        verifyNoInteractions(paymentService);
    }

    @Test
    void registrarPagoRejectsZeroAmount() throws Exception {
        mockMvc.perform(post("/pagos/ordenes/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "monto": 0,
                                  "metodoPago": "EFECTIVO"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void registrarTransferenciaWithoutReferenceReturnsBadRequestFromBusinessRule() throws Exception {
        when(paymentService.registrarPago(eq(10L), org.mockito.ArgumentMatchers.any(PaymentCreateRequestDto.class)))
                .thenThrow(new IllegalArgumentException("La referencia bancaria es obligatoria para transferencias."));

        mockMvc.perform(post("/pagos/ordenes/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "monto": 25.00,
                                  "metodoPago": "TRANSFERENCIA"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "La referencia bancaria es obligatoria para transferencias."));

        verify(paymentService).registrarPago(eq(10L), argThat(request ->
                request.getMetodoPago() == PaymentMethodE.TRANSFERENCIA
                        && request.getReferenciaBancaria() == null));
    }

    @Test
    void anularPagoReturnsCancelledTransaction() throws Exception {
        when(paymentService.anularPago(eq(20L), org.mockito.ArgumentMatchers.any(PaymentCancelRequestDto.class)))
                .thenReturn(new PaymentTransactionResponseDto(
                        20L,
                        "REC-20",
                        new BigDecimal("25.00"),
                        "TRANSFERENCIA",
                        "REF-12345",
                        null,
                        null,
                        "ANULADO",
                        "Pago duplicado por error",
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        LocalDateTime.of(2026, 12, 1, 11, 0),
                        "admin"));

        mockMvc.perform(patch("/pagos/20/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "motivoAnulacion": "Pago duplicado por error"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagoId").value(20))
                .andExpect(jsonPath("$.estadoPago").value("ANULADO"));

        verify(paymentService).anularPago(eq(20L), argThat(request ->
                "Pago duplicado por error".equals(request.getMotivoAnulacion())));
    }

    @Test
    void anularPagoRejectsReasonShorterThanTenCharacters() throws Exception {
        mockMvc.perform(patch("/pagos/20/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "motivoAnulacion": "error"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.motivoAnulacion").exists());

        verifyNoInteractions(paymentService);
    }

    @Test
    void obtenerResumenOrdenReturnsBalanceSummary() throws Exception {
        when(paymentService.obtenerResumenOrden(10L)).thenReturn(orderBalance());

        mockMvc.perform(get("/pagos/ordenes/10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.saldoPendiente").value(75.0))
                .andExpect(jsonPath("$.pagos[0].pagoId").value(20));

        verify(paymentService).obtenerResumenOrden(10L);
    }

    @Test
    void listarMisPagosClienteReturnsPaymentList() throws Exception {
        when(paymentService.listarMisPagosCliente()).thenReturn(List.of(clientPaymentState()));

        mockMvc.perform(get("/pagos/cliente/mis-pagos"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ordenId").value(10))
                .andExpect(jsonPath("$[0].abonos[0].pagoId").value(20));

        verify(paymentService).listarMisPagosCliente();
    }

    @Test
    void obtenerMisPagosPorOrdenReturnsOrderPaymentState() throws Exception {
        when(paymentService.obtenerMisPagosPorOrden(10L)).thenReturn(clientPaymentState());

        mockMvc.perform(get("/pagos/cliente/ordenes/10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.estadoPago").value("PAGO_PARCIAL"));

        verify(paymentService).obtenerMisPagosPorOrden(10L);
    }

    @Test
    void descargarComprobanteReturnsPdfBytesAndAttachmentHeader() throws Exception {
        byte[] pdf = "%PDF-test".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        when(paymentService.descargarComprobantePdf(20L)).thenReturn(pdf);

        mockMvc.perform(get("/pagos/20/comprobante"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"comprobante-pago-20.pdf\""))
                .andExpect(content().bytes(pdf));

        verify(paymentService).descargarComprobantePdf(20L);
    }

    private static PaymentTransactionResponseDto paymentTransaction() {
        return new PaymentTransactionResponseDto(
                20L,
                "REC-20",
                new BigDecimal("25.00"),
                "TRANSFERENCIA",
                "REF-12345",
                null,
                "Abono inicial",
                "ACTIVO",
                null,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                null,
                "admin");
    }

    private static OrderBalanceSummaryDto orderBalance() {
        return new OrderBalanceSummaryDto(
                10L,
                "ORD-10",
                "Ana Cliente",
                "Laptop Marca Modelo",
                "EN_REPARACION",
                new BigDecimal("100.00"),
                new BigDecimal("25.00"),
                new BigDecimal("75.00"),
                "PAGO_PARCIAL",
                LocalDateTime.of(2026, 12, 1, 10, 0),
                List.of(paymentTransaction()));
    }

    private static ClientPaymentStateDto clientPaymentState() {
        return new ClientPaymentStateDto(
                10L,
                "ORD-10",
                "Laptop Marca Modelo",
                new BigDecimal("100.00"),
                new BigDecimal("25.00"),
                new BigDecimal("75.00"),
                "PAGO_PARCIAL",
                List.of(new ClientPaymentStateDto.ClientAbonoDto(
                        20L,
                        "REC-20",
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        "TRANSFERENCIA",
                        new BigDecimal("25.00"),
                        "REF-12345")));
    }

    private static PaymentDashboardResponseDto paymentDashboard() {
        return new PaymentDashboardResponseDto(
                new BigDecimal("25.00"),
                new BigDecimal("75.00"),
                1L,
                List.of(orderBalance()));
    }
}
