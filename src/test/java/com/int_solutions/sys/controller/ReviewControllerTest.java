package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.reviewDto.ReviewCreateRequestDto;
import com.int_solutions.sys.dto.reviewDto.ReviewResponseDto;
import com.int_solutions.sys.security.JwtUtil;
import com.int_solutions.sys.security.TokenBlacklistService;
import com.int_solutions.sys.security.UserDetailsServiceImp;
import com.int_solutions.sys.service.reviewService.ReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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

@WebMvcTest(ReviewController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private UserDetailsServiceImp userDetailsService;

    @Test
    void crearResenaReturnsCreatedReview() throws Exception {
        when(reviewService.crearResena(eq(10L), org.mockito.ArgumentMatchers.any(ReviewCreateRequestDto.class)))
                .thenReturn(reviewResponse());

        mockMvc.perform(post("/ordenes/10/resena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "calificacion": 5,
                                  "comentario": "Excelente servicio y atención"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resenaId").value(7))
                .andExpect(jsonPath("$.ordenId").value(10))
                .andExpect(jsonPath("$.calificacion").value(5));

        verify(reviewService).crearResena(eq(10L), argThat(request ->
                request.getCalificacion() == 5
                        && "Excelente servicio y atención".equals(request.getComentario())));
    }

    @Test
    void crearResenaRejectsRatingOutsideAllowedRange() throws Exception {
        mockMvc.perform(post("/ordenes/10/resena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "calificacion": 6,
                                  "comentario": "Excelente servicio y atención"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void crearResenaRejectsRatingBelowAllowedRange() throws Exception {
        mockMvc.perform(post("/ordenes/10/resena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "calificacion": 0,
                                  "comentario": "El servicio no cumplió mis expectativas"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.calificacion").exists());

        verifyNoInteractions(reviewService);
    }

    @Test
    void crearResenaAllowsMinimumRatingAndOptionalComment() throws Exception {
        when(reviewService.crearResena(eq(10L), org.mockito.ArgumentMatchers.any(ReviewCreateRequestDto.class)))
                .thenReturn(new ReviewResponseDto(
                        8L,
                        10L,
                        "ORD-10",
                        "Tecnico de prueba",
                        1,
                        null,
                        LocalDateTime.of(2026, 12, 1, 10, 0)));

        mockMvc.perform(post("/ordenes/10/resena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "calificacion": 1
                                }
                                """))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.calificacion").value(1));

        verify(reviewService).crearResena(eq(10L), argThat(request ->
                request.getCalificacion() == 1 && request.getComentario() == null));
    }

    @Test
    void crearResenaRejectsCommentLongerThanFiveHundredCharacters() throws Exception {
        String comentario = "A".repeat(501);

        mockMvc.perform(post("/ordenes/10/resena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "calificacion": 5,
                                  "comentario": "%s"
                                }
                                """.formatted(comentario)))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.comentario").exists());

        verifyNoInteractions(reviewService);
    }

    @Test
    void crearResenaReturnsConflictWhenBusinessRulesRejectTheOrder() throws Exception {
        when(reviewService.crearResena(eq(10L), org.mockito.ArgumentMatchers.any(ReviewCreateRequestDto.class)))
                .thenThrow(new IllegalStateException(
                        "La reseña se habilitará únicamente cuando el equipo haya sido entregado."));

        mockMvc.perform(post("/ordenes/10/resena")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "calificacion": 5,
                                  "comentario": "Buen servicio"
                                }
                                """))
                .andDo(print())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        "La reseña se habilitará únicamente cuando el equipo haya sido entregado."));

        verify(reviewService).crearResena(eq(10L), org.mockito.ArgumentMatchers.any(ReviewCreateRequestDto.class));
    }

    @Test
    void obtenerResenaReturnsReviewForOrder() throws Exception {
        when(reviewService.obtenerPorOrden(10L)).thenReturn(reviewResponse());

        mockMvc.perform(get("/ordenes/10/resena"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resenaId").value(7))
                .andExpect(jsonPath("$.tecnicoNombreCompleto").value("Tecnico de prueba"))
                .andExpect(jsonPath("$.comentario").value("Excelente servicio y atención"));

        verify(reviewService).obtenerPorOrden(10L);
    }

    @Test
    void obtenerResenaReturnsBadRequestWhenNoReviewExists() throws Exception {
        when(reviewService.obtenerPorOrden(10L))
                .thenThrow(new IllegalArgumentException("No existe reseña registrada para esta orden."));

        mockMvc.perform(get("/ordenes/10/resena"))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No existe reseña registrada para esta orden."));

        verify(reviewService).obtenerPorOrden(10L);
    }

    private static ReviewResponseDto reviewResponse() {
        return new ReviewResponseDto(
                7L,
                10L,
                "ORD-10",
                "Tecnico de prueba",
                5,
                "Excelente servicio y atención",
                LocalDateTime.of(2026, 12, 1, 10, 0));
    }
}
