package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.diagnosisDto.DiagnosisRequestDto;
import com.int_solutions.sys.dto.diagnosisDto.DiagnosisResponseDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.diagnosisService.DiagnosisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

@WebMvcTest(DiagnosisController.class)
@AutoConfigureMockMvc(addFilters = false)
class DiagnosisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DiagnosisService diagnosisService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void emitirDiagnosticoReturnsCreatedDiagnosis() throws Exception {
        when(diagnosisService.emitirDiagnostico(
                eq(10L),
                org.mockito.ArgumentMatchers.any(DiagnosisRequestDto.class)))
                .thenReturn(diagnosisResponse());

        mockMvc.perform(post("/ordenes/10/diagnostico")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "causaProbableTecnico": "Falla en fuente de poder",
                                  "pruebasRealizadas": "Se midio voltaje de entrada",
                                  "posibilidadesReparacion": "TIENE_REPARACION",
                                  "repuestosRequeridos": "Fuente 12V",
                                  "valorManoObra": 45.00,
                                  "tiempoEstimado": 3,
                                  "observacionesTecnico": "Equipo evaluado en taller"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.posibilidadesReparacion").value("TIENE_REPARACION"))
                .andExpect(jsonPath("$.tiempoEstimado").value(3));

        verify(diagnosisService).emitirDiagnostico(eq(10L), argThat(request ->
                "Falla en fuente de poder".equals(request.getCausaProbableTecnico())
                        && "Se midio voltaje de entrada".equals(request.getPruebasRealizadas())
                        && "TIENE_REPARACION".equals(request.getPosibilidadesReparacion())
                        && request.getValorManoObra().compareTo(new BigDecimal("45.00")) == 0
                        && request.getTiempoEstimado() == 3));
    }

    @Test
    void emitirDiagnosticoRejectsInvalidRepairDecision() throws Exception {
        mockMvc.perform(post("/ordenes/10/diagnostico")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "causaProbableTecnico": "Falla en fuente de poder",
                                  "pruebasRealizadas": "Se midio voltaje de entrada",
                                  "posibilidadesReparacion": "INDEFINIDO",
                                  "valorManoObra": 45.00,
                                  "tiempoEstimado": 3
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diagnosisService);
    }

    @Test
    void obtenerDiagnosticoReturnsDiagnosisForOrder() throws Exception {
        when(diagnosisService.obtenerPorOrden(10L)).thenReturn(diagnosisResponse());

        mockMvc.perform(get("/ordenes/10/diagnostico"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.causaProbableTecnico").value("Falla en fuente de poder"))
                .andExpect(jsonPath("$.nuevoEstadoOrden").value("DIAGNOSTICADA"));

        verify(diagnosisService).obtenerPorOrden(10L);
    }

    private static DiagnosisResponseDto diagnosisResponse() {
        return new DiagnosisResponseDto(
                5L,
                10L,
                "ORD-10",
                "Tecnico de prueba",
                "Falla en fuente de poder",
                "Se midio voltaje de entrada",
                "TIENE_REPARACION",
                "Fuente 12V",
                new BigDecimal("45.00"),
                3,
                null,
                null,
                "Equipo evaluado en taller",
                LocalDateTime.of(2026, 12, 1, 10, 0),
                "DIAGNOSTICADA");
    }
}
