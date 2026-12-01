package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.filterDto.OrderFilterDto;
import com.int_solutions.sys.dto.workOrderDto.orderRequestDto.OrderCancelRequestDto;
import com.int_solutions.sys.dto.workOrderDto.orderRequestDto.OrderCreateRequestDto;
import com.int_solutions.sys.dto.workOrderDto.orderRequestDto.OrderUpdateReceptionRequestDto;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderClientDetailResponseDto;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderClientSummaryDto;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderDetailResponseDto;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderHistoryResponseDto;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderResponseDto;
import com.int_solutions.sys.entity.workOrder.OrderStatusE;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.workOrderService.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void crearOrdenReturnsCreatedOrder() throws Exception {
        when(orderService.crearOrden(org.mockito.ArgumentMatchers.any(OrderCreateRequestDto.class)))
                .thenReturn(orderResponse("SOLICITUD_RECIBIDA"));

        mockMvc.perform(post("/ordenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenId").value(12))
                .andExpect(jsonPath("$.estadoOrden").value("SOLICITUD_RECIBIDA"));

        verify(orderService).crearOrden(argThat(request ->
                request.getClienteId() == 2L
                        && request.getEquipoId() == 3L
                        && request.getTecnicoId() == 4L
                        && request.getFechaEstimadaEntrega().isAfter(LocalDate.now())));
    }

    @Test
    void crearOrdenRejectsMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/ordenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    void actualizarRecepcionReturnsUpdatedOrder() throws Exception {
        when(orderService.actualizarRecepcion(
                eq(12L),
                org.mockito.ArgumentMatchers.any(OrderUpdateReceptionRequestDto.class)))
                .thenReturn(orderResponse("RECIBIDO_POR_TECNICO"));

        mockMvc.perform(patch("/ordenes/12/recepcion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tecnicoId": 4,
                                  "fallaReportada": "El equipo no enciende",
                                  "accesorios": "Cargador original"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenId").value(12))
                .andExpect(jsonPath("$.estadoOrden").value("RECIBIDO_POR_TECNICO"));

        verify(orderService).actualizarRecepcion(eq(12L), argThat(request ->
                request.getTecnicoId() == 4L
                        && "El equipo no enciende".equals(request.getFallaReportada())
                        && "Cargador original".equals(request.getAccesorios())));
    }

    @Test
    void cancelarOrdenReturnsCancelledOrder() throws Exception {
        when(orderService.cancelarOrden(
                eq(12L),
                org.mockito.ArgumentMatchers.any(OrderCancelRequestDto.class)))
                .thenReturn(orderResponse("CANCELADO"));

        mockMvc.perform(patch("/ordenes/12/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "motivo": "El cliente ya no requiere la reparación"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOrden").value("CANCELADO"));

        verify(orderService).cancelarOrden(eq(12L), argThat(request ->
                "El cliente ya no requiere la reparación".equals(request.getMotivo())));
    }

    @Test
    void obtenerOrdenDetalleReturnsOrderDetails() throws Exception {
        when(orderService.obtenerOrdenDetalle(12L)).thenReturn(orderDetailResponse());

        mockMvc.perform(get("/ordenes/12"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datosGenerales.ordenId").value(12))
                .andExpect(jsonPath("$.historial[0].estadoNuevo").value("SOLICITUD_RECIBIDA"));

        verify(orderService).obtenerOrdenDetalle(12L);
    }

    @Test
    void listarBandejaTecnicoPassesFiltersToService() throws Exception {
        when(orderService.listarOrdenesTectico(org.mockito.ArgumentMatchers.any(OrderFilterDto.class)))
                .thenReturn(List.of(orderResponse("EN_DIAGNOSTICO")));

        mockMvc.perform(get("/ordenes/tecnico")
                        .param("estado", "EN_DIAGNOSTICO")
                        .param("busqueda", "laptop"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoOrden").value("EN_DIAGNOSTICO"));

        verify(orderService).listarOrdenesTectico(argThat(filter ->
                filter.tecnicoId() == null
                        && filter.estado() == OrderStatusE.EN_DIAGNOSTICO
                        && "laptop".equals(filter.busqueda())));
    }

    @Test
    void confirmarRecepcionReturnsUpdatedOrder() throws Exception {
        when(orderService.confirmarRecepcionFisica(12L))
                .thenReturn(orderResponse("RECIBIDO_POR_TECNICO"));

        mockMvc.perform(patch("/ordenes/tecnico/12/confirmar-recepcion"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOrden").value("RECIBIDO_POR_TECNICO"));

        verify(orderService).confirmarRecepcionFisica(12L);
    }

    @Test
    void iniciarDiagnosticoReturnsUpdatedOrder() throws Exception {
        when(orderService.iniciarDiagnostico(12L))
                .thenReturn(orderResponse("EN_DIAGNOSTICO"));

        mockMvc.perform(patch("/ordenes/tecnico/12/iniciar-diagnostico"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOrden").value("EN_DIAGNOSTICO"));

        verify(orderService).iniciarDiagnostico(12L);
    }

    @Test
    void listarMisReparacionesReturnsClientOrders() throws Exception {
        when(orderService.listarOrdenesCliente()).thenReturn(List.of(clientOrderSummary()));

        mockMvc.perform(get("/ordenes/cliente/mis-reparaciones"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ordenId").value(12))
                .andExpect(jsonPath("$[0].estadoOrden").value("EN_DIAGNOSTICO"));

        verify(orderService).listarOrdenesCliente();
    }

    @Test
    void detalleReparacionClienteReturnsClientOrderDetails() throws Exception {
        when(orderService.obtenerDetalleOrdenCliente(12L)).thenReturn(clientOrderDetail());

        mockMvc.perform(get("/ordenes/cliente/mis-reparaciones/12"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.estadoActual").value("EN_DIAGNOSTICO"))
                .andExpect(jsonPath("$.lineaTiempo[0].estado").value("SOLICITUD_RECIBIDA"));

        verify(orderService).obtenerDetalleOrdenCliente(12L);
    }

    @Test
    void consultaGlobalAdminPassesFiltersAndPageableToService() throws Exception {
        when(orderService.consultarGlobalAdmin(
                org.mockito.ArgumentMatchers.any(OrderFilterDto.class),
                org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(orderResponse("EN_DIAGNOSTICO")), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/ordenes/admin")
                        .param("tecnicoId", "4")
                        .param("estado", "EN_DIAGNOSTICO")
                        .param("busqueda", "laptop")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sort", "ordenId,desc"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ordenId").value(12))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(orderService).consultarGlobalAdmin(
                argThat(filter -> filter.tecnicoId() == 4L
                        && filter.estado() == OrderStatusE.EN_DIAGNOSTICO
                        && "laptop".equals(filter.busqueda())),
                argThat(pageable -> pageable.getPageNumber() == 0
                        && pageable.getPageSize() == 5
                        && pageable.getSort().getOrderFor("ordenId") != null));
    }

    private static String validCreateRequest() {
        return """
                {
                  "clienteId": 2,
                  "equipoId": 3,
                  "tecnicoId": 4,
                  "fechaEstimadaEntrega": "%s"
                }
                """.formatted(LocalDate.now().plusDays(5));
    }

    private static OrderResponseDto orderResponse(String status) {
        return new OrderResponseDto(
                12L,
                "ORD-12",
                status,
                LocalDate.now().plusDays(5),
                null,
                2L,
                "Cliente de prueba",
                3L,
                "Laptop Marca Modelo",
                "El equipo no enciende",
                4L,
                "Tecnico de prueba");
    }

    private static OrderDetailResponseDto orderDetailResponse() {
        return new OrderDetailResponseDto(
                orderResponse("SOLICITUD_RECIBIDA"),
                LocalDateTime.of(2026, 12, 1, 10, 0),
                "Administrativo de prueba",
                "Cargador original",
                null,
                List.of(new OrderHistoryResponseDto(
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        "Administrativo de prueba",
                        "ADMINISTRATIVO",
                        null,
                        "SOLICITUD_RECIBIDA",
                        "Orden creada")));
    }

    private static OrderClientSummaryDto clientOrderSummary() {
        return new OrderClientSummaryDto(
                12L,
                "ORD-12",
                OrderStatusE.EN_DIAGNOSTICO,
                "Laptop Marca Modelo",
                LocalDate.now(),
                LocalDate.now().plusDays(5),
                null);
    }

    private static OrderClientDetailResponseDto clientOrderDetail() {
        return new OrderClientDetailResponseDto(
                12L,
                "ORD-12",
                "EN_DIAGNOSTICO",
                LocalDate.now(),
                LocalDate.now().plusDays(5),
                "Marca Modelo",
                "SERIE-123",
                null,
                List.of(new OrderClientDetailResponseDto.EstadoLineaTiempoDto(
                        "SOLICITUD_RECIBIDA",
                        LocalDateTime.of(2026, 12, 1, 10, 0))));
    }
}
