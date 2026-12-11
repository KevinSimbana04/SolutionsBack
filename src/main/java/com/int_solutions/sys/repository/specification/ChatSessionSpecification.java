package com.int_solutions.sys.repository.specification;

import com.int_solutions.sys.dto.chatbotDto.ChatSessionFilterDto;
import com.int_solutions.sys.entity.chatbot.ChatSession;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class ChatSessionSpecification {

    private ChatSessionSpecification() {}

    public static Specification<ChatSession> conFiltros(ChatSessionFilterDto filtro) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filtro.fechaInicio() != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("fechaInicio"),
                        filtro.fechaInicio().atStartOfDay()
                ));
            }
            if (filtro.fechaFin() != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("fechaInicio"),
                        filtro.fechaFin().atTime(LocalTime.MAX)
                ));
            }
            if (filtro.estado() != null) {
                predicates.add(cb.equal(root.get("estado"), filtro.estado()));
            }
            if (filtro.busqueda() != null && !filtro.busqueda().isBlank()) {
                String patron = "%" + filtro.busqueda().trim().toLowerCase() + "%";
                var clienteJoin = root.join("cliente", JoinType.LEFT);
                var ticketJoin = root.join("ticketPreRegistro", JoinType.LEFT);

                Predicate porTicket = cb.like(cb.lower(ticketJoin.get("codigoTicket")), patron);
                Predicate porNombreTicket = cb.like(cb.lower(ticketJoin.get("nombreCliente")), patron);
                Predicate porCedulaTicket = cb.like(cb.lower(ticketJoin.get("identificacionCliente")), patron);
                Predicate porNombreCliente = cb.like(cb.lower(clienteJoin.get("nombres")), patron);
                Predicate porApellidoCliente = cb.like(cb.lower(clienteJoin.get("apellidos")), patron);
                Predicate porCedulaCliente = cb.like(cb.lower(clienteJoin.get("identificacion")), patron);

                predicates.add(cb.or(
                        porTicket, porNombreTicket, porCedulaTicket,
                        porNombreCliente, porApellidoCliente, porCedulaCliente
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}