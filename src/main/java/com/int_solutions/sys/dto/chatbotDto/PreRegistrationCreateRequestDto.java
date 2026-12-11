package com.int_solutions.sys.dto.chatbotDto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PreRegistrationCreateRequestDto {
    @NotBlank(message = "El nombre del cliente es obligatorio")
    @Size(min = 3, max = 120, message = "El nombre debe tener entre 3 y 120 caracteres")
    private String nombreCliente;

    @NotBlank(message = "La identificación es obligatoria")
    @Pattern(regexp = "^\\d{10}(\\d{3})?$", message = "La identificación debe tener 10 o 13 dígitos numéricos")
    private String identificacionCliente;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "^\\d{10}$", message = "El teléfono debe tener exactamente 10 dígitos")
    private String telefonoCliente;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Ingrese un correo electrónico válido")
    private String correoCliente;

    @NotBlank(message = "El tipo de equipo es obligatorio")
    @Size(max = 50, message = "El tipo de equipo no puede superar 50 caracteres")
    private String tipoEquipo;

    @NotBlank(message = "La marca es obligatoria")
    @Size(max = 60, message = "La marca no puede superar 60 caracteres")
    private String marca;

    @NotBlank(message = "El modelo es obligatorio")
    @Size(max = 80, message = "El modelo no puede superar 80 caracteres")
    private String modelo;

    @NotBlank(message = "La falla reportada es obligatoria")
    @Size(min = 10, max = 500, message = "La falla reportada debe tener al menos 10 caracteres")
    private String fallaReportada;

    @Size(max = 255, message = "Los accesorios no pueden superar 255 caracteres")
    private String accesorios;
}
