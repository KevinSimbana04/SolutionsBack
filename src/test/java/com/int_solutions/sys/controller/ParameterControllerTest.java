package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.parameterDto.ParameterGeneralDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.parameterService.ParameterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ParameterController.class)
@AutoConfigureMockMvc(addFilters = false)
class ParameterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParameterService parameterService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void obtenerParametrosReturnsCurrentParameters() throws Exception {
        when(parameterService.obtenerParametros()).thenReturn(parameterResponse());

        mockMvc.perform(get("/parametros"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iva").value(15))
                .andExpect(jsonPath("$.tiempoGarantia").value(2))
                .andExpect(jsonPath("$.tiempoMaximoEntrega").value(5))
                .andExpect(jsonPath("$.tiempoLimiteDiagnostico").value(3))
                .andExpect(jsonPath("$.tiempoLimitePresupuesto").value(3));

        verify(parameterService).obtenerParametros();
    }

    @Test
    void actualizarParametrosReturnsUpdatedValuesAndUsesAuthenticatedUsername() throws Exception {
        when(parameterService.actualizarParametros(
                org.mockito.ArgumentMatchers.any(ParameterGeneralDto.class),
                org.mockito.ArgumentMatchers.eq("admin")))
                .thenReturn(updatedParameterResponse());

        mockMvc.perform(put("/parametros")
                        .principal(new UsernamePasswordAuthenticationToken("admin", "N/A", List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "iva": 12,
                                  "tiempoGarantia": 3,
                                  "tiempoMaximoEntrega": 5,
                                  "tiempoLimiteDiagnostico": 2,
                                  "tiempoLimitePresupuesto": 1
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iva").value(12))
                .andExpect(jsonPath("$.tiempoGarantia").value(3))
                .andExpect(jsonPath("$.mensaje").value("Parámetros actualizados"));

        verify(parameterService).actualizarParametros(argThat(request ->
                        request.getIva() == 12
                                && request.getTiempoGarantia() == 3
                                && request.getTiempoMaximoEntrega() == 5
                                && request.getTiempoLimiteDiagnostico() == 2
                                && request.getTiempoLimitePresupuesto() == 1),
                org.mockito.ArgumentMatchers.eq("admin"));
    }

    @Test
    void actualizarParametrosRejectsValuesOutsideAllowedRange() throws Exception {
        mockMvc.perform(put("/parametros")
                        .principal(new UsernamePasswordAuthenticationToken("admin", "N/A", List.of()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "iva": 101,
                                  "tiempoGarantia": 3,
                                  "tiempoMaximoEntrega": 5,
                                  "tiempoLimiteDiagnostico": 2,
                                  "tiempoLimitePresupuesto": 1
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(parameterService);
    }

    private static ParameterGeneralDto parameterResponse() {
        return ParameterGeneralDto.builder()
                .iva(15)
                .tiempoGarantia(2)
                .tiempoMaximoEntrega(5)
                .tiempoLimiteDiagnostico(3)
                .tiempoLimitePresupuesto(3)
                .build();
    }

    private static ParameterGeneralDto updatedParameterResponse() {
        return ParameterGeneralDto.builder()
                .iva(12)
                .tiempoGarantia(3)
                .tiempoMaximoEntrega(5)
                .tiempoLimiteDiagnostico(2)
                .tiempoLimitePresupuesto(1)
                .mensaje("Parámetros actualizados")
                .build();
    }

}
