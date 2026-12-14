package com.int_solutions.sys.service.chatbotService;

import com.int_solutions.sys.dto.chatbotDto.*;
import com.int_solutions.sys.dto.equipmentDto.EquipmentRequestDto;
import com.int_solutions.sys.dto.equipmentDto.EquipmentResponseDto;
import com.int_solutions.sys.dto.workOrderDto.orderResponseDto.OrderResponseDto;
import com.int_solutions.sys.entity.chatbot.*;
import com.int_solutions.sys.entity.equipment.EquipmentType;
import com.int_solutions.sys.entity.user.Customer;
import com.int_solutions.sys.entity.user.Employee;
import com.int_solutions.sys.entity.workOrder.Order;
import com.int_solutions.sys.mapper.ChatbotMapper;
import com.int_solutions.sys.repository.*;
import com.int_solutions.sys.repository.specification.ChatSessionSpecification;
import com.int_solutions.sys.service.chatbotService.tools.ChatbotTool;
import com.int_solutions.sys.service.equipmentService.EquipmentService;
import com.int_solutions.sys.service.workOrderService.OrderService;
import com.int_solutions.sys.util.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ChatbotServiceImp implements ChatbotService {

    private static final String TAG_NO_COMPRENDE = "[NO_COMPRENDE]";
    private static final String SYSTEM_PROMPT = """
            Eres el asistente virtual de INT-SOLUTIONS (taller de servicio técnico de equipos informáticos en Quito, Ecuador).
            Responde siempre en español, de forma amable, natural y concisa (máximo 4 o 5 líneas).
            Información oficial del taller:
            - Horario: lunes a viernes de 08:30 a 18:00 y sábados de 09:00 a 13:00.
            - Servicios: diagnóstico y reparación de laptops, PCs, teléfonos, tablets, impresoras, monitores y cámaras.
            - Garantía técnica: 2 días hábiles desde la entrega física.
            Reglas de conversación:
            1. 1. Si el cliente pregunta por una posible falla técnica, oriéntalo brevemente sobre posibles causas generales, aclara que el diagnóstico definitivo requiere revisión física e invítalo a pre-registrar su equipo sugiriendo en una línea qué accesorios básicos debería llevar según esa falla (ej. cargador original si es problema de encendido/batería, cables de poder/video en monitores, etc.).
            2. Si quiere consultar su orden, pídele su código de orden (ej. OT-2026-0001) y su cédula/RUC; cuando los tengas, llama a la función consultar_orden.
            3. Si quiere ingresar o pre-registrar un equipo averiado:
                  - Pídele los datos faltantes (tipo de equipo, marca, modelo exacto y falla detallada; si no está verificado en sesión, pide también nombre, cédula/RUC, teléfono de 10 dígitos y correo).
                  - Una vez conozcas el equipo y la falla, NO le preguntes de forma genérica "qué accesorios tienes": sugiérele específicamente qué accesorios conviene traer según la falla (por ejemplo: "Para revisar ese problema de batería/encendido, por favor trae tu laptop junto con el cargador original") y pregúntale si confirma llevarlos o si llevará otro/ninguno.
                  - NO llames a crear_preregistro hasta que el usuario confirme los accesorios (o indique "ninguno"). Prohibido inventar datos o usar "N/A".
            4. Nunca inventes estados de órdenes, saldos ni códigos de ticket fuera de las funciones.
            5. Si es un reclamo complejo o no puedes resolver la consulta con esta información, responde únicamente con: [NO_COMPRENDE]
            6. Si el usuario dice que no quiere continuar con un pre-registro o consulta, NO uses [NO_COMPRENDE] ni cierres la charla; indícale amablemente que puede escribir "menu" para ver todas las opciones nuevamente.
            """;

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PreRegistrationTicketRepository ticketRepository;
    private final OrderRepository orderRepository;
    private final BudgetRepository budgetRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final EquipmentService equipmentService;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final UserRepository userRepository;
    private final OrderService orderService;
    private final SecurityContextHelper securityContextHelper;
    private final GeminiClientService geminiClientService;
    private final ChatbotMapper chatbotMapper;
    private final ChatbotMenuHelper chatbotMenuHelper;
    private final List<ChatbotTool> tools;
    private final ChatSseService chatSseService;

    // =========================================================================
    // HU-024: PÚBLICO / CLIENTE
    // =========================================================================

    @Override
    @Transactional
    public ChatSessionDetailDto iniciarSesion() {
        Customer cliente = obtenerClienteAutenticadoOpcional();

        ChatSession sesion = ChatSession.builder()
                .cliente(cliente)
                .estado(ChatSessionStatusE.ATENDIDO_IA)
                .verificacionCompletada(cliente != null)
                .build();
        ChatSession guardada = chatSessionRepository.save(sesion);

        String saludo = cliente != null
                ? "¡Hola " + cliente.getNombres() + "! Bienvenido a INT-SOLUTIONS.\n\n" + chatbotMenuHelper.construirMenuTexto()
                : "¡Hola! Soy el asistente virtual de INT-SOLUTIONS.\n"
                + "Por favor, ingresa tu número de cédula o RUC para verificar si ya eres cliente.\n"
                + "Si aún no tienes cuenta, escribe \"sin cuenta\" para continuar.";

        ChatMessage bienvenida = guardarMensaje(guardada, ChatSenderTypeE.CHATBOT_IA, saludo);
        return chatbotMapper.toDetailDto(guardada, List.of(bienvenida));
    }

    @Override
    @Transactional(readOnly = true)
    public ChatSessionDetailDto obtenerSesionPublica(String codigoSesion) {
        ChatSession sesion = buscarPorCodigo(codigoSesion);
        List<ChatMessage> mensajes = chatMessageRepository.findBySesion_SesionIdOrderByFechaEnvioAsc(sesion.getSesionId());
        return chatbotMapper.toDetailDto(sesion, mensajes);
    }

    @Override
    @Transactional
    public ChatMessageResponseDto enviarMensajeCliente(String codigoSesion, ChatMessageRequestDto request) {
        ChatSession sesion = buscarPorCodigo(codigoSesion);
        if (sesion.getEstado() == ChatSessionStatusE.CERRADO) {
            throw new IllegalStateException("Esta conversación ya fue cerrada. Por favor, inicie una nueva sesión.");
        }

        String texto = request.getContenido().trim();
        ChatMessage msgCliente = guardarMensaje(sesion, ChatSenderTypeE.CLIENTE, texto);

        if (sesion.getEstado() == ChatSessionStatusE.TRANSFERIDO_HUMANO
                || sesion.getEstado() == ChatSessionStatusE.EN_ATENCION_HUMANA) {
            ChatMessageResponseDto dto = chatbotMapper.toMessageDto(msgCliente);
            chatSseService.emitirMensaje(codigoSesion, dto);
            chatSseService.emitirActualizacionBandeja("NUEVO_MENSAJE", sesion.getSesionId());
            return dto;
        }


        if (!sesion.isVerificacionCompletada()) {
            return chatbotMapper.toMessageDto(procesarVerificacionInicial(sesion, texto));
        }


        String lower = texto.toLowerCase();
        if (lower.equals("menu") || lower.equals("menú") || lower.equals("opciones")) {
            return chatbotMapper.toMessageDto(
                    guardarMensaje(sesion, ChatSenderTypeE.CHATBOT_IA, chatbotMenuHelper.construirMenuTexto())
            );
        }

        if(lower.contains("no quiero")|| lower.contains("cancelar")
                || lower.contains("volver")||lower.contains("atras") ||
                lower.contains("atrás")|| lower.contains("otra cosa") || lower.contains("ninguno")
        ){
            sesion.setIntentosFallidosIa(0);
            chatSessionRepository.save(sesion);
            return chatbotMapper.toMessageDto(guardarMensaje(
                    sesion,
                    ChatSenderTypeE.CHATBOT_IA,
                    "Entendido, no hay problema. ¿En qué más te puedo ayudar?\n\n"
                    + chatbotMenuHelper.construirMenuTexto()
            ));
        }


        var opcionOpt = chatbotMenuHelper.detectar(texto);
        if (opcionOpt.isPresent()) {
            ChatbotMenuOption opcion = opcionOpt.get();
            if (opcion.isRequiereTransferencia()) {
                return chatbotMapper.toMessageDto(
                        ejecutarTransferencia(sesion, "Usuario seleccionó: " + opcion.getTitulo())
                );
            }
            return chatbotMapper.toMessageDto(
                    guardarMensaje(sesion, ChatSenderTypeE.CHATBOT_IA, chatbotMenuHelper.construirMensajeGuia(opcion, sesion.getCliente()))
            );
        }

        if (lower.contains("hablar con un asesor") || lower.contains("asesor humano") || lower.contains("agente humano")) {
            return chatbotMapper.toMessageDto(ejecutarTransferencia(sesion, "Solicitud explícita del cliente"));
        }


        List<ChatMessage> recientes = new ArrayList<>(
                chatMessageRepository.findTop8BySesion_SesionIdOrderByFechaEnvioDesc(sesion.getSesionId())
        );
        Collections.reverse(recientes);

        var contents = new ArrayList<>();
        for (ChatMessage m : recientes) {
            contents.add(Map.of(
                    "role", m.getRemitente() == ChatSenderTypeE.CLIENTE ? "user" : "model",
                    "parts", List.of(Map.of("text", m.getContenido()))
            ));
        }

        String promptContextual = construirSystemPrompt(sesion.getCliente());
        var turno = geminiClientService.generarTurno(promptContextual, contents);

        int maxPasos = 3;
        while (turno != null && turno.esLlamadaFuncion() && maxPasos-- > 0) {
            Map<String, Object> resultadoFuncion = ejecutarHerramienta(codigoSesion, turno.functionName(), turno.args());

            contents.add(Map.of("role", "model", "parts", List.of(turno.rawModelPart())));
            contents.add(Map.of("role", "user", "parts", List.of(Map.of("functionResponse", Map.of(
                    "name", turno.functionName(),
                    "response", resultadoFuncion
            )))));

            turno = geminiClientService.generarTurno(promptContextual, contents);
        }

        String respuestaIa = turno != null ? turno.text() : null;

        if (respuestaIa == null || respuestaIa.contains(TAG_NO_COMPRENDE)) {
            sesion.setIntentosFallidosIa(sesion.getIntentosFallidosIa() + 1);
            chatSessionRepository.save(sesion);

            if (sesion.getIntentosFallidosIa() >= 2) {
                return chatbotMapper.toMessageDto(
                        ejecutarTransferencia(sesion, "IA no pudo resolver tras 2 intentos consecutivos")
                );
            }

            return chatbotMapper.toMessageDto(guardarMensaje(
                    sesion,
                    ChatSenderTypeE.CHATBOT_IA,
                    "No logré comprender del todo tu consulta. ¿Podrías detallarla un poco más, escribir \"menu\" para ver las opciones o presionar 'Transferir con un asesor humano'?"
            ));
        }

        sesion.setIntentosFallidosIa(0);
        chatSessionRepository.save(sesion);
        return chatbotMapper.toMessageDto(guardarMensaje(sesion, ChatSenderTypeE.CHATBOT_IA, respuestaIa.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public ChatOrderLookupResponseDto consultarOrdenRapida(ChatOrderLookupRequestDto request) {
        Order orden = orderRepository.findByCodigoIgnoreCaseAndCliente_Identificacion(
                        request.getCodigoOrden().trim(),
                        request.getIdentificacion().trim()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró una orden de trabajo con ese código y documento de identidad."
                ));

        BigDecimal saldo = budgetRepository.findByOrdenTrabajo_OrdenId(orden.getOrdenId())
                .filter(b -> "APROBADO".equals(b.getEstadoPresupuesto()))
                .map(b -> b.getTotalPagar().subtract(paymentRepository.sumarTotalAbonadoActivo(orden.getOrdenId())))
                .orElse(BigDecimal.ZERO);

        return chatbotMapper.toOrderLookupDto(orden, saldo.max(BigDecimal.ZERO));
    }

    @Override
    @Transactional
    public PreRegistrationTicketDto registrarTicketPreRegistro(String codigoSesion, PreRegistrationCreateRequestDto request) {
        ChatSession sesion = buscarPorCodigo(codigoSesion);
        if (sesion.getTicketPreRegistro() != null) {
            throw new IllegalStateException("Esta sesión ya tiene un ticket de pre-registro generado ("
                    + sesion.getTicketPreRegistro().getCodigoTicket() + ").");
        }

        String codigoTicket = generarCodigoTicket();
        PreRegistrationTicket ticket = chatbotMapper.toTicketEntity(request, codigoTicket, sesion);
        PreRegistrationTicket guardado = ticketRepository.save(ticket);

        guardarMensaje(
                sesion,
                ChatSenderTypeE.CHATBOT_IA,
                "¡Pre-registro completado! Tu código de ticket es " + codigoTicket
                        + ". Preséntalo en nuestro local para agilizar el ingreso de tu "
                        + guardado.getMarca() + " " + guardado.getModelo() + "."
        );

        return chatbotMapper.toTicketDto(guardado);
    }

    @Override
    @Transactional
    public ChatSessionDetailDto solicitarTransferenciaHumano(String codigoSesion, String motivo) {
        ChatSession sesion = buscarPorCodigo(codigoSesion);
        if (sesion.getEstado() == ChatSessionStatusE.CERRADO) {
            throw new IllegalStateException("No se puede transferir una sesión cerrada.");
        }
        ejecutarTransferencia(sesion, motivo != null && !motivo.isBlank() ? motivo : "Transferencia solicitada por el usuario");
        List<ChatMessage> mensajes = chatMessageRepository.findBySesion_SesionIdOrderByFechaEnvioAsc(sesion.getSesionId());
        return chatbotMapper.toDetailDto(sesion, mensajes);
    }

    @Override
    @Transactional
    public ChatSessionDetailDto cerrarSesionPublica(String codigoSesion) {
        ChatSession sesion = buscarPorCodigo(codigoSesion);
        if (sesion.getEstado() == ChatSessionStatusE.CERRADO) {
            throw new IllegalStateException("La sesión ya se encontraba cerrada.");
        }

        sesion.setEstado(ChatSessionStatusE.CERRADO);
        sesion.setFechaCierre(LocalDateTime.now());
        chatSessionRepository.save(sesion);
        chatSseService.emitirActualizacionBandeja("SESION_CERRADA", sesion.getSesionId());

        guardarMensaje(
                sesion,
                ChatSenderTypeE.CHATBOT_IA,
                "Has finalizado la conversación. ¡Gracias por comunicarte con INT-SOLUTIONS!"
        );

        List<ChatMessage> mensajes = chatMessageRepository
                .findBySesion_SesionIdOrderByFechaEnvioAsc(sesion.getSesionId());
        return chatbotMapper.toDetailDto(sesion, mensajes);
    }


    @Override
    @Transactional(readOnly = true)
    public List<ChatSessionSummaryDto> listarBandejaAdministrativo() {
        List<ChatSession> sesiones = chatSessionRepository.findByEstadoInOrderByFechaUltimoMensajeDesc(
                List.of(ChatSessionStatusE.TRANSFERIDO_HUMANO, ChatSessionStatusE.EN_ATENCION_HUMANA)
        );
        return sesiones.stream()
                .map(s -> chatbotMapper.toSummaryDto(s, chatMessageRepository.countBySesion_SesionId(s.getSesionId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ChatSessionDetailDto obtenerDetalleSesion(Long sesionId) {
        ChatSession sesion = chatSessionRepository.findWithDetalleBySesionId(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión de chat no encontrada."));
        return chatbotMapper.toDetailDto(sesion, sesion.getMensajes());
    }

    @Override
    @Transactional
    public ChatMessageResponseDto responderComoAdministrativo(Long sesionId, ChatMessageRequestDto request) {
        Employee admin = securityContextHelper.obtenerEmpleadoEnSesion();
        ChatSession sesion = chatSessionRepository.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión de chat no encontrada."));

        if (sesion.getEstado() == ChatSessionStatusE.CERRADO) {
            throw new IllegalStateException("La sesión ya está cerrada.");
        }

        sesion.setEstado(ChatSessionStatusE.EN_ATENCION_HUMANA);
        sesion.setAdministrativoAsignado(admin);
        chatSessionRepository.save(sesion);

        ChatMessage msg = guardarMensaje(sesion, ChatSenderTypeE.ADMINISTRATIVO, request.getContenido().trim());
        ChatMessageResponseDto dto = chatbotMapper.toMessageDto(msg);
        chatSseService.emitirMensaje(sesion.getCodigoSesion(), dto);
        return dto;
    }

    @Override
    @Transactional
    public ChatSessionDetailDto cerrarSesion(Long sesionId) {
        ChatSession sesion = chatSessionRepository.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión de chat no encontrada."));

        if (sesion.getEstado() == ChatSessionStatusE.CERRADO) {
            throw new IllegalStateException("La sesión ya se encontraba cerrada.");
        }

        sesion.setEstado(ChatSessionStatusE.CERRADO);
        sesion.setFechaCierre(LocalDateTime.now());
        chatSessionRepository.save(sesion);
        chatSseService.emitirActualizacionBandeja("SESION_CERRADA", sesion.getSesionId());

        guardarMensaje(
                sesion,
                ChatSenderTypeE.ADMINISTRATIVO,
                "La sesión de atención ha sido finalizada. Gracias por comunicarte con INT-SOLUTIONS."
        );

        List<ChatMessage> mensajes = chatMessageRepository.findBySesion_SesionIdOrderByFechaEnvioAsc(sesionId);
        return chatbotMapper.toDetailDto(sesion, mensajes);
    }

    @Override
    @Transactional(readOnly = true)
    public PreRegistrationTicketDto buscarTicketPorCodigo(String codigoTicket) {
        PreRegistrationTicket ticket = ticketRepository.findByCodigoTicketIgnoreCase(codigoTicket.trim())
                .orElseThrow(() -> new IllegalArgumentException("No existe un ticket con el código " + codigoTicket));
        return chatbotMapper.toTicketDto(ticket);
    }

    @Override
    @Transactional
    public OrderResponseDto convertirTicketAOrden(String codigoTicket, ConvertTicketToOrderRequestDto request) {
        PreRegistrationTicket ticket = ticketRepository.findByCodigoTicketIgnoreCase(codigoTicket.trim())
                .orElseThrow(() -> new IllegalArgumentException("Ticket no encontrado: " + codigoTicket));

        if (ticket.getEstado() != TicketStatusE.SOLICITUD_RECIBIDA) {
            throw new IllegalStateException("Este ticket ya fue convertido o cancelado previamente.");
        }

        Customer cliente = customerRepository.findByIdentificacion(ticket.getIdentificacionCliente())
                .orElseThrow(() -> new IllegalStateException(
                        "El cliente con identificación " + ticket.getIdentificacionCliente()
                                + " aún no está registrado. Regístrelo primero en el módulo de Clientes."
                ));

        EquipmentType tipoEquipo = equipmentTypeRepository.findById(request.getTipoEquipoId())
                .orElseThrow(() -> new IllegalArgumentException("Tipo de equipo no encontrado."));

        EquipmentRequestDto equipoRequest = chatbotMapper.toEquipmentRequestDto(ticket, request, cliente, tipoEquipo);
        EquipmentResponseDto equipoGuardado = equipmentService.registrarEquipo(equipoRequest);

        LocalDate fechaEstimada = request.getFechaEstimadaEntrega() != null
                ? request.getFechaEstimadaEntrega()
                : LocalDate.now().plusDays(5);

        OrderResponseDto ordenCreada = orderService.crearOrden(
                chatbotMapper.toOrderCreateRequestDto(cliente, equipoGuardado.equipoId(), request, fechaEstimada)
        );

        Order ordenRef = orderRepository.getReferenceById(ordenCreada.ordenId());
        ticket.setOrdenGenerada(ordenRef);
        ticket.setEstado(TicketStatusE.CONVERTIDO_ORDEN);
        ticket.setFechaConversion(LocalDateTime.now());
        ticketRepository.save(ticket);

        return ordenCreada;
    }


    @Override
    @Transactional(readOnly = true)
    public ChatMetricsDashboardDto consultarSupervisionAdmin(ChatSessionFilterDto filtro) {
        if (filtro.fechaInicio() != null && filtro.fechaFin() != null
                && filtro.fechaInicio().isAfter(filtro.fechaFin())) {
            throw new IllegalArgumentException("El rango de fechas es inválido.");
        }

        List<ChatSession> sesiones = chatSessionRepository.findAll(
                ChatSessionSpecification.conFiltros(filtro),
                Sort.by(Sort.Order.desc("fechaUltimoMensaje"))
        );

        long total = sesiones.size();
        long resueltasIa = sesiones.stream().filter(ChatSession::isResueltoPorIa).count();
        long transferidas = total - resueltasIa;

        double tasaIa = total == 0 ? 0.0 : Math.round((resueltasIa * 10000.0) / total) / 100.0;
        double tasaTransferencia = total == 0 ? 0.0 : Math.round((transferidas * 10000.0) / total) / 100.0;

        List<ChatSessionSummaryDto> lista = sesiones.stream()
                .map(s -> chatbotMapper.toSummaryDto(s, chatMessageRepository.countBySesion_SesionId(s.getSesionId())))
                .toList();

        return new ChatMetricsDashboardDto(total, resueltasIa, transferidas, tasaIa, tasaTransferencia, lista);
    }


    private Map<String, Object> ejecutarHerramienta(String codigoSesion, String nombre, Map<String, Object> args) {
        try {
            return tools.stream()
                    .filter(t -> t.getName().equals(nombre))
                    .findFirst()
                    .map(t -> t.execute(codigoSesion, args))
                    .orElse(Map.of("ok", false, "error", "Herramienta no reconocida: " + nombre));
        } catch (Exception e) {
            return Map.of("ok", false, "error", e.getMessage());
        }
    }

    private ChatMessage procesarVerificacionInicial(ChatSession sesion, String texto) {
        String soloDigitos = texto.replaceAll("\\D", "");
        String lower = texto.toLowerCase();

        if (soloDigitos.length() == 10 || soloDigitos.length() == 13) {
            Optional<Customer> clienteOpt = customerRepository.findByIdentificacion(soloDigitos);
            sesion.setVerificacionCompletada(true);

            if (clienteOpt.isPresent()) {
                Customer cliente = clienteOpt.get();
                sesion.setCliente(cliente);
                chatSessionRepository.save(sesion);
                return guardarMensaje(
                        sesion,
                        ChatSenderTypeE.CHATBOT_IA,
                        "¡Gracias, " + cliente.getNombres() + " " + cliente.getApellidos()
                                + "! Hemos verificado tu cuenta.\n\n" + chatbotMenuHelper.construirMenuTexto()
                );
            }
            chatSessionRepository.save(sesion);
            return guardarMensaje(
                    sesion,
                    ChatSenderTypeE.CHATBOT_IA,
                    "No encontramos una cuenta con el documento " + soloDigitos
                            + ", pero puedes continuar como visitante.\n\n" + chatbotMenuHelper.construirMenuTexto()
            );
        }

        if (lower.contains("sin cuenta") || lower.contains("no tengo") || lower.contains("nuevo") || lower.contains("continuar")) {
            sesion.setVerificacionCompletada(true);
            chatSessionRepository.save(sesion);
            return guardarMensaje(
                    sesion,
                    ChatSenderTypeE.CHATBOT_IA,
                    "¡Perfecto! Puedes continuar sin cuenta.\n\n" + chatbotMenuHelper.construirMenuTexto()
            );
        }

        return guardarMensaje(
                sesion,
                ChatSenderTypeE.CHATBOT_IA,
                "Por favor, ingresa tu número de cédula (10 dígitos) o RUC (13 dígitos) para verificarte, o escribe \"sin cuenta\" para continuar."
        );
    }

    private String construirSystemPrompt(Customer cliente) {
        String tiposEquipo = equipmentTypeRepository.findAll().stream()
                .map(t -> t.getNombreEquipo().name())
                .collect(java.util.stream.Collectors.joining(", "));

        StringBuilder sb = new StringBuilder(SYSTEM_PROMPT);
        if (!tiposEquipo.isBlank()) {
            sb.append("\nTipos de equipo soportados en el taller: ").append(tiposEquipo).append(".");
        }
        if (cliente != null) {
            sb.append("\nCliente verificado en sesión (úsalos automáticamente en las herramientas sin volver a pedirlos): ")
                    .append("Nombre=").append(cliente.getNombres()).append(" ").append(cliente.getApellidos())
                    .append(", Identificación=").append(cliente.getIdentificacion())
                    .append(", Teléfono=").append(cliente.getTelefono())
                    .append(", Correo=").append(cliente.getUsuario().getCorreo()).append(".");
        }
        return sb.toString();
    }

    private ChatSession buscarPorCodigo(String codigoSesion) {
        return chatSessionRepository.findByCodigoSesion(codigoSesion)
                .orElseThrow(() -> new IllegalArgumentException("Sesión de chat no encontrada."));
    }

    private ChatMessage guardarMensaje(ChatSession sesion, ChatSenderTypeE remitente, String contenido) {
        sesion.setFechaUltimoMensaje(LocalDateTime.now());
        chatSessionRepository.save(sesion);
        return chatMessageRepository.save(ChatMessage.builder()
                .sesion(sesion)
                .remitente(remitente)
                .contenido(contenido)
                .build());
    }

    private ChatMessage ejecutarTransferencia(ChatSession sesion, String motivo) {
        sesion.setEstado(ChatSessionStatusE.TRANSFERIDO_HUMANO);
        sesion.setResueltoPorIa(false);
        sesion.setMotivoTransferencia(motivo);
        sesion.setFechaTransferencia(LocalDateTime.now());
        chatSessionRepository.save(sesion);

        chatSseService.emitirActualizacionBandeja("NUEVA_TRANSFERENCIA", sesion.getSesionId());

        return guardarMensaje(
                sesion,
                ChatSenderTypeE.CHATBOT_IA,
                "Estoy transfiriendo su consulta a uno de nuestros asesores humanos. En breve te responderán por este mismo chat."
        );
    }

    private Customer obtenerClienteAutenticadoOpcional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userRepository.findByNombreUsuario(auth.getName())
                .flatMap(u -> customerRepository.findByUsuario_UsuarioId(u.getUsuarioId()))
                .orElse(null);
    }

    private String generarCodigoTicket() {
        String prefijo = "TCK-" + LocalDate.now().getYear() + "-";
        long correlativo = ticketRepository.countByCodigoTicketStartingWith(prefijo) + 1;
        return prefijo + String.format("%04d", correlativo);
    }
}