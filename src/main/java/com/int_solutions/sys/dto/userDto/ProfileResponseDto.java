package com.int_solutions.sys.dto.userDto;

public record ProfileResponseDto(
        Long usuarioId,
        String nombreUsuario,
        String rol,
        String nombres,
        String apellidos,
        String identificacion,
        String correo,
        String telefono,
        String direccion,
        String fotoUsuario
) {
}
