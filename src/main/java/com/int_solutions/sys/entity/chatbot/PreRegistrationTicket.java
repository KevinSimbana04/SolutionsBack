package com.int_solutions.sys.entity.chatbot;

import com.int_solutions.sys.entity.workOrder.Order;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_preregistro")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreRegistrationTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_id")
    private Long ticketId;

    @Column(name = "codigo_ticket", nullable = false, unique = true, updatable = false, length = 20)
    private String codigoTicket;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 25)
    private TicketStatusE estado = TicketStatusE.SOLICITUD_RECIBIDA;

    // Datos de contacto recopilados por el chatbot
    @Column(name = "nombre_cliente", nullable = false, length = 120)
    private String nombreCliente;

    @Column(name = "identificacion_cliente", nullable = false, length = 20)
    private String identificacionCliente;

    @Column(name = "telefono_cliente", nullable = false, length = 20)
    private String telefonoCliente;

    @Column(name = "correo_cliente", nullable = false, length = 120)
    private String correoCliente;

    // Datos preliminares del equipo averiado
    @Column(name = "tipo_equipo", nullable = false, length = 50)
    private String tipoEquipo;

    @Column(name = "marca", nullable = false, length = 60)
    private String marca;

    @Column(name = "modelo", nullable = false, length = 80)
    private String modelo;

    @Column(name = "falla_reportada", nullable = false, columnDefinition = "TEXT")
    private String fallaReportada;

    @Column(name = "accesorios")
    private String accesorios;

    @Builder.Default
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(name = "fecha_conversion")
    private LocalDateTime fechaConversion;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sesion_id", unique = true)
    private ChatSession sesion;

    // Se vincula cuando el Administrativo convierte el ticket en una Orden de Trabajo (HU-023)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orden_trabajo_id", unique = true)
    private Order ordenGenerada;
}
