package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.userDto.employeeDto.EmployeeRequestDto;
import com.int_solutions.sys.dto.userDto.employeeDto.EmployeeResponseDto;
import com.int_solutions.sys.entity.auth.RoleE;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.employeeService.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmployeeController.class)
@AutoConfigureMockMvc(addFilters = false)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void crearEmpleadoReturnsCreatedEmployee() throws Exception {
        when(employeeService.crearEmpleado(org.mockito.ArgumentMatchers.any(EmployeeRequestDto.class)))
                .thenReturn(employeeResponse());

        mockMvc.perform(post("/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validEmployeeRequest()))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.empleadoId").value(12))
                .andExpect(jsonPath("$.identificacion").value("1710034065"))
                .andExpect(jsonPath("$.nombres").value("Ana Maria"))
                .andExpect(jsonPath("$.cargo").value("Tecnica"));

        verify(employeeService).crearEmpleado(argThat(request ->
                "1710034065".equals(request.getIdentificacion())
                        && "Ana Maria".equals(request.getNombres())
                        && request.getRol() == RoleE.TECNICO
                        && "Tecnica".equals(request.getCargo())));
    }

    @Test
    void crearEmpleadoRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.identificacion").exists());

        verifyNoInteractions(employeeService);
    }

    @Test
    void listarEmpleadosReturnsEmployeeList() throws Exception {
        when(employeeService.listarEmpleados()).thenReturn(List.of(employeeResponse()));

        mockMvc.perform(get("/empleados"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].empleadoId").value(12))
                .andExpect(jsonPath("$[0].nombres").value("Ana Maria"));

        verify(employeeService).listarEmpleados();
    }

    @Test
    void obtenerEmpleadoReturnsEmployeeById() throws Exception {
        when(employeeService.obtenerPorId(12L)).thenReturn(employeeResponse());

        mockMvc.perform(get("/empleados/12"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empleadoId").value(12))
                .andExpect(jsonPath("$.correo").value("ana@example.com"));

        verify(employeeService).obtenerPorId(12L);
    }

    @Test
    void actualizarEmpleadoReturnsUpdatedEmployee() throws Exception {
        when(employeeService.actualizarEmpleado(
                eq(12L),
                org.mockito.ArgumentMatchers.any(EmployeeRequestDto.class)))
                .thenReturn(employeeResponse());

        mockMvc.perform(put("/empleados/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validEmployeeRequest()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empleadoId").value(12))
                .andExpect(jsonPath("$.cargo").value("Tecnica"));

        verify(employeeService).actualizarEmpleado(eq(12L), argThat(request ->
                "1710034065".equals(request.getIdentificacion())
                        && request.getRol() == RoleE.TECNICO
                        && "Tecnica".equals(request.getCargo())));
    }

    @Test
    void desactivarEmpleadoReturnsSuccessMessage() throws Exception {
        mockMvc.perform(patch("/empleados/12/desactivar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "motivo": "Fin de contrato"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje")
                        .value("Cuenta de usuario desactivada exitosamente"));

        verify(employeeService).desactivarEmpleado(12L, "Fin de contrato");
    }

    private static String validEmployeeRequest() {
        return """
                {
                  "identificacion": "1710034065",
                  "nombres": "Ana Maria",
                  "apellidos": "Perez Lopez",
                  "telefono": "0998765432",
                  "correo": "ana@example.com",
                  "direccion": "Av. Amazonas 123",
                  "rol": "TECNICO",
                  "cargo": "Tecnica"
                }
                """;
    }

    private static EmployeeResponseDto employeeResponse() {
        return EmployeeResponseDto.builder()
                .empleadoId(12L)
                .usuarioId(24L)
                .identificacion("1710034065")
                .nombres("Ana Maria")
                .apellidos("Perez Lopez")
                .telefono("0998765432")
                .direccion("Av. Amazonas 123")
                .cargo("Tecnica")
                .rol("TECNICO")
                .correo("ana@example.com")
                .estadoCuenta(true)
                .bloqueado(false)
                .fechaCreacion(LocalDate.of(2026, 1, 15))
                .mensaje("Empleado registrado exitosamente")
                .build();
    }

}
