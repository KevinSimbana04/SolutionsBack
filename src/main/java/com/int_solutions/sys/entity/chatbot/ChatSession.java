package com.int_solutions.sys.entity.chatbot;

import com.int_solutions.sys.entity.user.Customer;
import com.int_solutions.sys.entity.user.Employee;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "session_chat")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sesion_id")
    private Long sesionId;

    @Builder.Default
    @Column(name = "codigo_sesion", nullable = false, unique = true, updatable = false, length = 36)
    private String codigoSesion = UUID.randomUUID().toString();

    @Builder.Default
    @Column(name = "verificacion_completada", nullable = false, columnDefinition = "boolean default false")
    private boolean verificacionCompletada = false;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private ChatSessionStatusE estado = ChatSessionStatusE.ATENDIDO_IA;

    @Builder.Default
    @Column(name = "intentos_fallidos_ia", nullable = false)
    private int intentosFallidosIa = 0;

    @Builder.Default
    @Column(name = "resuelto_por_ia", nullable = false)
    private boolean resueltoPorIa = true;

    @Column(name = "motivo_transferencia")
    private String motivoTransferencia;

    @Builder.Default
    @Column(name = "fecha_inicio", nullable = false, updatable = false)
    private LocalDateTime fechaInicio = LocalDateTime.now();

    @Builder.Default
    @Column(name = "fecha_ultimo_mensaje", nullable = false)
    private LocalDateTime fechaUltimoMensaje = LocalDateTime.now();

    @Column(name = "fecha_transferencia")
    private LocalDateTime fechaTransferencia;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Customer cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "administrativo_id")
    private Employee administrativoAsignado;

    @OneToMany(mappedBy = "sesion", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @OrderBy("fechaEnvio ASC")
    @Builder.Default
    private List<ChatMessage> mensajes = new ArrayList<>();

    @OneToOne(mappedBy = "sesion", fetch = FetchType.LAZY)
    private PreRegistrationTicket ticketPreRegistro;

}