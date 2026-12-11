package com.int_solutions.sys.dto.chatbotDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatOrderLookupRequestDto {
    @NotBlank(message = "El código de orden es obligatorio")
    @Size(min = 5, max = 30, message = "Código de orden inválido")
    private String codigoOrden;

    @NotBlank(message = "La identificación es obligatoria")
    @Size(min = 10, max = 13, message = "Ingrese una cédula (10) o RUC (13) válido")
    private String identificacion;
}
