package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.userDto.customerDto.CustomerRequestDto;
import com.int_solutions.sys.dto.userDto.customerDto.CustomerResponseDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.customerService.CustomerService;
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

@WebMvcTest(CustomerController.class)
@AutoConfigureMockMvc(addFilters = false)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void crearClienteReturnsCreatedCustomer() throws Exception {
        when(customerService.crearCliente(org.mockito.ArgumentMatchers.any(CustomerRequestDto.class)))
                .thenReturn(customerResponse());

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCustomerRequest()))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value(12))
                .andExpect(jsonPath("$.identificacion").value("1710034065"))
                .andExpect(jsonPath("$.nombres").value("Ana Maria"))
                .andExpect(jsonPath("$.correo").value("ana@example.com"));

        verify(customerService).crearCliente(argThat(request ->
                "1710034065".equals(request.getIdentificacion())
                        && "Ana Maria".equals(request.getNombres())
                        && "ana@example.com".equals(request.getCorreo())));
    }

    @Test
    void crearClienteRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.identificacion").exists());

        verifyNoInteractions(customerService);
    }

    @Test
    void listarClientesPassesSearchTermToService() throws Exception {
        when(customerService.listarClientes("Ana")).thenReturn(List.of(customerResponse()));

        mockMvc.perform(get("/clientes").param("buscar", "Ana"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clienteId").value(12))
                .andExpect(jsonPath("$[0].nombres").value("Ana Maria"));

        verify(customerService).listarClientes("Ana");
    }

    @Test
    void listarClientesWithoutSearchPassesNullToService() throws Exception {
        when(customerService.listarClientes(null)).thenReturn(List.of());

        mockMvc.perform(get("/clientes"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(customerService).listarClientes(null);
    }

    @Test
    void obtenerClienteReturnsCustomerById() throws Exception {
        when(customerService.obtenerPorId(12L)).thenReturn(customerResponse());

        mockMvc.perform(get("/clientes/12"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clienteId").value(12))
                .andExpect(jsonPath("$.correo").value("ana@example.com"));

        verify(customerService).obtenerPorId(12L);
    }

    @Test
    void actualizarClienteReturnsUpdatedCustomer() throws Exception {
        when(customerService.actualizarCliente(
                eq(12L),
                org.mockito.ArgumentMatchers.any(CustomerRequestDto.class)))
                .thenReturn(customerResponse());

        mockMvc.perform(put("/clientes/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCustomerRequest()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clienteId").value(12))
                .andExpect(jsonPath("$.nombres").value("Ana Maria"));

        verify(customerService).actualizarCliente(eq(12L), argThat(request ->
                "1710034065".equals(request.getIdentificacion())
                        && "Ana Maria".equals(request.getNombres())
                        && "ana@example.com".equals(request.getCorreo())));
    }

    @Test
    void desactivarClienteReturnsSuccessMessage() throws Exception {
        mockMvc.perform(patch("/clientes/12/desactivar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "motivo": "Solicitud del cliente"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje")
                        .value("Cuenta de usuario desactivada exitosamente"));

        verify(customerService).desactivarCliente(12L, "Solicitud del cliente");
    }

    private static String validCustomerRequest() {
        return """
                {
                  "identificacion": "1710034065",
                  "nombres": "Ana Maria",
                  "apellidos": "Perez Lopez",
                  "telefono": "0998765432",
                  "correo": "ana@example.com",
                  "direccion": "Av. Amazonas 123"
                }
                """;
    }

    private static CustomerResponseDto customerResponse() {
        return CustomerResponseDto.builder()
                .clienteId(12L)
                .usuarioId(24L)
                .identificacion("1710034065")
                .nombres("Ana Maria")
                .apellidos("Perez Lopez")
                .telefono("0998765432")
                .direccion("Av. Amazonas 123")
                .correo("ana@example.com")
                .nombreUsuario("ana.maria")
                .rol("CLIENTE")
                .estadoCuenta(true)
                .bloqueado(false)
                .fechaCreacion(LocalDate.of(2026, 1, 15))
                .mensaje("Cliente registrado exitosamente")
                .build();
    }

}
