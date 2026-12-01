package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.authDto.AuthRequestDto;
import com.int_solutions.sys.dto.authDto.AuthResponseDto;
import com.int_solutions.sys.dto.authDto.ConfigureCredentialsRequestDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.authService.AuthService;
import com.int_solutions.sys.service.userService.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @MockitoBean
    private UserService userService;

    @Test
    void loginReturnsAuthenticationResponse() throws Exception {
        when(authService.login(org.mockito.ArgumentMatchers.any(AuthRequestDto.class)))
                .thenReturn(AuthResponseDto.builder()
                        .token("jwt-de-prueba")
                        .nombreUsuario("usuario")
                        .rol("ADMIN")
                        .tiempoExpiracionMinutos(60)
                        .requiereCambioClave(false)
                        .mensaje("Inicio de sesión exitoso")
                        .build());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreUsuario": "usuario",
                                  "contrasenia": "ClaveSegura123"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-de-prueba"))
                .andExpect(jsonPath("$.nombreUsuario").value("usuario"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));

        verify(authService).login(argThat(request ->
                "usuario".equals(request.getNombreUsuario())
                        && "ClaveSegura123".equals(request.getContrasenia())));
    }

    @Test
    void loginRejectsRequestWithMissingPassword() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreUsuario": "usuario"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void logoutRevokesBearerToken() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer jwt-de-prueba"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje")
                        .value("Sesión cerrada exitosamente."));

        verify(tokenBlacklistService).revocarToken("jwt-de-prueba");
    }

    @Test
    void logoutWithoutBearerTokenStillReturnsOkWithoutRevokingToken() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Basic credenciales"))
                .andDo(print())
                .andExpect(status().isOk());

        verifyNoInteractions(tokenBlacklistService);
    }

    @Test
    void configurarCredencialesDelegatesToService() throws Exception {
        mockMvc.perform(post("/auth/configurar-credenciales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioActual": "usuario",
                                  "contraseniaActual": "ClaveActual123",
                                  "nuevoUsuario": "nuevoUsuario",
                                  "nuevaContrasenia": "ClaveNueva123"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje")
                        .value("Credenciales actualizadas exitosamente. Ya puede iniciar sesión con su nueva contraseña."));

        verify(authService).configurarCredencialesIniciales(argThat(
                (ConfigureCredentialsRequestDto request) ->
                        "usuario".equals(request.getUsuarioActual())
                                && "ClaveActual123".equals(request.getContraseniaActual())
                                && "nuevoUsuario".equals(request.getNuevoUsuario())
                                && "ClaveNueva123".equals(request.getNuevaContrasenia())));
    }

    @Test
    void configurarCredencialesRejectsShortNewPassword() throws Exception {
        mockMvc.perform(post("/auth/configurar-credenciales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioActual": "usuario",
                                  "contraseniaActual": "ClaveActual123",
                                  "nuevaContrasenia": "corta"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void activarCuentaReturnsUsernameFromService() throws Exception {
        when(userService.activarCuenta("token-de-activacion")).thenReturn("usuario");

        mockMvc.perform(post("/auth/activar-cuenta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "token": "token-de-activacion"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreUsuario").value("usuario"))
                .andExpect(jsonPath("$.mensaje")
                        .value("Cuenta activada exitosamente. Por favor, inicie sesión con su usuario y contraseña temporal."));

        verify(userService).activarCuenta("token-de-activacion");
    }

    @Test
    void activarCuentaReturnsEmptyUsernameWhenServiceReturnsNull() throws Exception {
        when(userService.activarCuenta("token-de-activacion")).thenReturn(null);

        mockMvc.perform(post("/auth/activar-cuenta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "token": "token-de-activacion"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreUsuario").value(""));
    }

}
