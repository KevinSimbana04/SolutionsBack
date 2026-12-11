package com.int_solutions.sys.dto.chatbotDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConvertTicketToOrderRequestDto {
    @NotBlank(message = "El número de serie es obligatorio")
    @Size(min = 5, max = 30, message = "El número de serie debe tener entre 5 y 30 caracteres")
    private String numeroSerie;

    @NotBlank(message = "El color del equipo es obligatorio")
    @Size(max = 30, message = "El color no puede superar 30 caracteres")
    private String color;

    @NotBlank(message = "El estado físico inicial es obligatorio")
    @Size(min = 10, max = 300, message = "El estado físico inicial debe tener al menos 10 caracteres")
    private String estadoFisicoInicial;

    @NotBlank(message = "Es obligatorio adjuntar la fotografía inicial del equipo")
    private String fotografiaInicial;

    @NotNull(message = "Debe seleccionar el tipo de equipo")
    private Long tipoEquipoId;

    @NotNull(message = "Debe asignar un técnico responsable")
    private Long tecnicoId;

    private LocalDate fechaEstimadaEntrega;

    @Size(max = 300, message = "Las observaciones no pueden superar 300 caracteres")
    private String observaciones;
}
