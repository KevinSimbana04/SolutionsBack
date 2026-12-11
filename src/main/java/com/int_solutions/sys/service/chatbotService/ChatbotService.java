package com.int_solutions.sys.service.chatbotService;

import com.int_solutions.sys.dto.chatbotDto.*;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderResponseDto;

import java.util.List;

public interface ChatbotService {
    // HU-024 (Público / Cliente)
    ChatSessionDetailDto iniciarSesion();
    ChatSessionDetailDto obtenerSesionPublica(String codigoSesion);
    ChatMessageResponseDto enviarMensajeCliente(String codigoSesion, ChatMessageRequestDto request);
    ChatOrderLookupResponseDto consultarOrdenRapida(ChatOrderLookupRequestDto request);
    PreRegistrationTicketDto registrarTicketPreRegistro(String codigoSesion, PreRegistrationCreateRequestDto request);
    ChatSessionDetailDto solicitarTransferenciaHumano(String codigoSesion, String motivo);
    ChatSessionDetailDto cerrarSesionPublica(String codigoSesion);

    // HU-023 (Administrativo)
    List<ChatSessionSummaryDto> listarBandejaAdministrativo();
    ChatSessionDetailDto obtenerDetalleSesion(Long sesionId);
    ChatMessageResponseDto responderComoAdministrativo(Long sesionId, ChatMessageRequestDto request);
    ChatSessionDetailDto cerrarSesion(Long sesionId);
    PreRegistrationTicketDto buscarTicketPorCodigo(String codigoTicket);
    OrderResponseDto convertirTicketAOrden(String codigoTicket, ConvertTicketToOrderRequestDto request);

    // HU-020 (Administrador)
    ChatMetricsDashboardDto consultarSupervisionAdmin(ChatSessionFilterDto filtro);
}
