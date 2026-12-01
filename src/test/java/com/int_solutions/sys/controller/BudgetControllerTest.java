package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.budgetDto.ApprovedSparePartDto;
import com.int_solutions.sys.dto.budgetDto.BudgetCreateRequestDto;
import com.int_solutions.sys.dto.budgetDto.BudgetRespondRequestDto;
import com.int_solutions.sys.dto.budgetDto.BudgetResponseDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.budgetService.BudgetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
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

@WebMvcTest(BudgetController.class)
@AutoConfigureMockMvc(addFilters = false)
class BudgetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BudgetService budgetService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void emitirPresupuestoReturnsCreatedBudget() throws Exception {
        when(budgetService.emitirPresupuesto(eq(10L), org.mockito.ArgumentMatchers.any(BudgetCreateRequestDto.class)))
                .thenReturn(budgetResponse("PENDIENTE"));

        mockMvc.perform(post("/ordenes/10/presupuesto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "costoManoObra": 50.00,
                                  "repuestos": [
                                    {
                                      "nombreRepuesto": "Filtro",
                                      "cantidad": 2,
                                      "costoUnitario": 10.00
                                    }
                                  ]
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.estadoPresupuesto").value("PENDIENTE"))
                .andExpect(jsonPath("$.costoManoObra").value(50.0));

        verify(budgetService).emitirPresupuesto(eq(10L), argThat(request ->
                request.getCostoManoObra().compareTo(new BigDecimal("50.00")) == 0
                        && request.getRepuestos().size() == 1
                        && "Filtro".equals(request.getRepuestos().get(0).getNombreRepuesto())
                        && request.getRepuestos().get(0).getCantidad() == 2));
    }

    @Test
    void emitirPresupuestoRejectsNegativeLaborCost() throws Exception {
        mockMvc.perform(post("/ordenes/10/presupuesto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "costoManoObra": -1.00
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(budgetService);
    }

    @Test
    void consultarPresupuestoReturnsBudgetForOrder() throws Exception {
        when(budgetService.consultarPresupuesto(10L)).thenReturn(budgetResponse("PENDIENTE"));

        mockMvc.perform(get("/ordenes/10/presupuesto"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.totalPagar").value(80.5));

        verify(budgetService).consultarPresupuesto(10L);
    }

    @Test
    void listarRepuestosAprobadosReturnsApprovedParts() throws Exception {
        when(budgetService.listarRepuestosAprobados(10L))
                .thenReturn(List.of(new ApprovedSparePartDto(7L, "Filtro", 2, false)));

        mockMvc.perform(get("/ordenes/10/presupuesto/repuestos-aprobados"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].nombreRepuesto").value("Filtro"))
                .andExpect(jsonPath("$[0].cantidad").value(2));

        verify(budgetService).listarRepuestosAprobados(10L);
    }

    @Test
    void responderPresupuestoReturnsUpdatedBudget() throws Exception {
        when(budgetService.responderPresupuesto(
                eq(10L),
                org.mockito.ArgumentMatchers.any(BudgetRespondRequestDto.class)))
                .thenReturn(budgetResponse("APROBADO"));

        mockMvc.perform(patch("/ordenes/10/presupuesto/responder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "APROBAR",
                                  "confirmacion": true
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.estadoPresupuesto").value("APROBADO"));

        verify(budgetService).responderPresupuesto(eq(10L), argThat(request ->
                "APROBAR".equals(request.getDecision())
                        && Boolean.TRUE.equals(request.getConfirmacion())));
    }

    private static BudgetResponseDto budgetResponse(String status) {
        return new BudgetResponseDto(
                3L,
                10L,
                "ORD-10",
                "Marca Modelo",
                new BigDecimal("50.00"),
                new BigDecimal("20.00"),
                new BigDecimal("70.00"),
                new BigDecimal("10.50"),
                new BigDecimal("80.50"),
                status,
                "APROBADO".equals(status),
                null,
                null,
                null,
                null,
                List.of(new BudgetResponseDto.SparePartResponseDto(
                        7L, "Filtro", 2, new BigDecimal("10.00"), false)));
    }
}
