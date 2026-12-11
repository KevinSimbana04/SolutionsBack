package com.int_solutions.sys.mapper;

import com.int_solutions.sys.dto.chatbotDto.*;
import com.int_solutions.sys.dto.equipmentDto.EquipmentRequestDto;
import com.int_solutions.sys.dto.workOrderDto.orderRequestDto.OrderCreateRequestDto;
import com.int_solutions.sys.entity.chatbot.ChatMessage;
import com.int_solutions.sys.entity.chatbot.ChatSession;
import com.int_solutions.sys.entity.chatbot.PreRegistrationTicket;
import com.int_solutions.sys.entity.equipment.EquipmentType;
import com.int_solutions.sys.entity.user.Customer;
import com.int_solutions.sys.entity.workOrder.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ChatbotMapper {

    // =========================================================================
    // 1. ENTRADA: DTO -> Entidad
    // =========================================================================

    @Mapping(target = "ticketId", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaConversion", ignore = true)
    @Mapping(target = "ordenGenerada", ignore = true)
    @Mapping(source = "codigoTicket", target = "codigoTicket")
    @Mapping(source = "sesion", target = "sesion")
    PreRegistrationTicket toTicketEntity(
            PreRegistrationCreateRequestDto request,
            String codigoTicket,
            ChatSession sesion
    );

    // =========================================================================
    // 2. SALIDA: Entidad -> DTO
    // =========================================================================

    @Mapping(source = "remitente", target = "remitente")
    ChatMessageResponseDto toMessageDto(ChatMessage message);

    @Mapping(source = "estado", target = "estado")
    @Mapping(source = "ordenGenerada.ordenId", target = "ordenGeneradaId")
    @Mapping(source = "ordenGenerada.codigo", target = "codigoOrdenGenerada")
    PreRegistrationTicketDto toTicketDto(PreRegistrationTicket ticket);

    @Mapping(source = "sesion.sesionId", target = "sesionId")
    @Mapping(source = "sesion.codigoSesion", target = "codigoSesion")
    @Mapping(source = "sesion.estado", target = "estado")
    @Mapping(source = "sesion.resueltoPorIa", target = "resueltoPorIa")
    @Mapping(target = "clienteNombre", expression = "java(obtenerNombreCliente(sesion))")
    @Mapping(target = "administrativoNombre", expression = "java(obtenerNombreAdmin(sesion))")
    @Mapping(source = "sesion.ticketPreRegistro.codigoTicket", target = "codigoTicket")
    @Mapping(source = "sesion.fechaInicio", target = "fechaInicio")
    @Mapping(source = "sesion.fechaUltimoMensaje", target = "fechaUltimoMensaje")
    @Mapping(source = "totalMensajes", target = "totalMensajes")
    ChatSessionSummaryDto toSummaryDto(ChatSession sesion, int totalMensajes);

    @Mapping(source = "sesion.sesionId", target = "sesionId")
    @Mapping(source = "sesion.codigoSesion", target = "codigoSesion")
    @Mapping(source = "sesion.estado", target = "estado")
    @Mapping(source = "sesion.resueltoPorIa", target = "resueltoPorIa")
    @Mapping(source = "sesion.motivoTransferencia", target = "motivoTransferencia")
    @Mapping(target = "clienteNombre", expression = "java(obtenerNombreCliente(sesion))")
    @Mapping(target = "administrativoNombre", expression = "java(obtenerNombreAdmin(sesion))")
    @Mapping(source = "sesion.fechaInicio", target = "fechaInicio")
    @Mapping(source = "sesion.fechaTransferencia", target = "fechaTransferencia")
    @Mapping(source = "sesion.fechaCierre", target = "fechaCierre")
    @Mapping(source = "sesion.ticketPreRegistro", target = "ticket")
    @Mapping(source = "mensajes", target = "mensajes")
    ChatSessionDetailDto toDetailDto(ChatSession sesion, List<ChatMessage> mensajes);

    @Mapping(source = "orden.codigo", target = "codigoOrden")
    @Mapping(target = "equipoResumen",
            expression = "java(orden.getEquipo() != null ? orden.getEquipo().getMarca() + \" \" + orden.getEquipo().getModelo() : null)")
    @Mapping(source = "orden.estadoOrden.tipoEstado", target = "estadoOrden")
    @Mapping(source = "orden.fechaEstimadaEntrega", target = "fechaEstimadaEntrega")
    @Mapping(source = "saldoPendiente", target = "saldoPendiente")
    ChatOrderLookupResponseDto toOrderLookupDto(Order orden, BigDecimal saldoPendiente);

    @Mapping(source = "cliente.clienteId", target = "clienteId")
    @Mapping(source = "tipoEquipo.nombreEquipo", target = "tipoEquipo")
    @Mapping(source = "ticket.marca", target = "marca")
    @Mapping(source = "ticket.modelo", target = "modelo")
    @Mapping(target = "numeroSerie", expression = "java(request.getNumeroSerie().trim())")
    @Mapping(target = "color", expression = "java(request.getColor().trim())")
    @Mapping(target = "accesorios", expression = "java(ticket.getAccesorios() != null && !ticket.getAccesorios().isBlank() ? ticket.getAccesorios() : \"Ninguno\")")
    @Mapping(target = "estadoFisicoInicial", expression = "java(request.getEstadoFisicoInicial().trim())")
    @Mapping(source = "request.fotografiaInicial", target = "fotografiaInicial")
    @Mapping(source = "ticket.fallaReportada", target = "fallaReportada")
    @Mapping(source = "request.observaciones", target = "observaciones")
    EquipmentRequestDto toEquipmentRequestDto(
            PreRegistrationTicket ticket,
            ConvertTicketToOrderRequestDto request,
            Customer cliente,
            EquipmentType tipoEquipo
    );

    @Mapping(source = "cliente.clienteId", target = "clienteId")
    @Mapping(source = "equipoId", target = "equipoId")
    @Mapping(source = "request.tecnicoId", target = "tecnicoId")
    @Mapping(source = "fechaEstimada", target = "fechaEstimadaEntrega")
    OrderCreateRequestDto toOrderCreateRequestDto(
            Customer cliente,
            Long equipoId,
            ConvertTicketToOrderRequestDto request,
            LocalDate fechaEstimada
    );

    // =========================================================================
    // 3. HELPERS NULL-SAFE
    // =========================================================================

    default String obtenerNombreCliente(ChatSession sesion) {
        if (sesion == null) return "Usuario anónimo";
        if (sesion.getCliente() != null) {
            return sesion.getCliente().getNombres() + " " + sesion.getCliente().getApellidos();
        }
        if (sesion.getTicketPreRegistro() != null) {
            return sesion.getTicketPreRegistro().getNombreCliente();
        }
        return "Usuario anónimo";
    }

    default String obtenerNombreAdmin(ChatSession sesion) {
        if (sesion == null || sesion.getAdministrativoAsignado() == null) {
            return null;
        }
        var admin = sesion.getAdministrativoAsignado();
        return admin.getNombres() + " " + admin.getApellidos();
    }
}
