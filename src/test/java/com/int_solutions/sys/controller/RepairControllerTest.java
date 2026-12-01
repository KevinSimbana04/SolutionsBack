package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.repairDto.RepairRequestDto;
import com.int_solutions.sys.dto.repairDto.RepairResponseDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.repairService.RepairService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RepairController.class)
@AutoConfigureMockMvc(addFilters = false)
class RepairControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepairService repairService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void registrarReparacionReturnsCreatedProgress() throws Exception {
        when(repairService.registrarAvanceReparacion(
                eq(10L),
                org.mockito.ArgumentMatchers.any(RepairRequestDto.class)))
                .thenReturn(repairResponse());

        mockMvc.perform(post("/ordenes/10/reparacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "estadoOperativo": "EN_REPARACION",
                                  "bitacoraDeAcciones": "Reemplazo de componente dañado",
                                  "repuestosUtilizadosIds": [7]
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.estadoOperativo").value("EN_REPARACION"))
                .andExpect(jsonPath("$.nuevoEstadoOrden").value("EN_REPARACION"));

        verify(repairService).registrarAvanceReparacion(eq(10L), argThat(request ->
                "EN_REPARACION".equals(request.getEstadoOperativo())
                        && "Reemplazo de componente dañado".equals(request.getBitacoraDeAcciones())
                        && request.getRepuestosUtilizadosIds().equals(List.of(7L))));
    }

    @Test
    void registrarReparacionRejectsInvalidOperationalState() throws Exception {
        mockMvc.perform(post("/ordenes/10/reparacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "estadoOperativo": "ESTADO_INVALIDO",
                                  "bitacoraDeAcciones": "Reemplazo de componente dañado"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repairService);
    }

    @Test
    void listarBitacoraReturnsRepairProgressList() throws Exception {
        when(repairService.listarPorOrden(10L)).thenReturn(List.of(repairResponse()));

        mockMvc.perform(get("/ordenes/10/reparacion"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ordenId").value(10))
                .andExpect(jsonPath("$[0].bitacoraDeAcciones")
                        .value("Reemplazo de componente dañado"));

        verify(repairService).listarPorOrden(10L);
    }

    private static RepairResponseDto repairResponse() {
        return new RepairResponseDto(
                8L,
                10L,
                "ORD-10",
                "Tecnico de prueba",
                "EN_REPARACION",
                "Reemplazo de componente dañado",
                null,
                null,
                null,
                null,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                null,
                "EN_REPARACION");
    }
}
