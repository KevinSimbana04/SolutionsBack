package com.int_solutions.sys.dto.chatbotDto;

import java.time.LocalDateTime;

public record PreRegistrationTicketDto(
        Long ticketId,
        String codigoTicket,
        String estado,
        String nombreCliente,
        String identificacionCliente,
        String telefonoCliente,
        String correoCliente,
        String tipoEquipo,
        String marca,
        String modelo,
        String fallaReportada,
        String accesorios,
        LocalDateTime fechaCreacion,
        Long ordenGeneradaId,
        String codigoOrdenGenerada
) {
}
