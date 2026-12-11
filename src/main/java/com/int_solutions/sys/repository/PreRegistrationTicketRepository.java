package com.int_solutions.sys.repository;

import com.int_solutions.sys.entity.chatbot.PreRegistrationTicket;
import com.int_solutions.sys.entity.chatbot.TicketStatusE;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PreRegistrationTicketRepository extends JpaRepository<PreRegistrationTicket, Long> {
    long countByCodigoTicketStartingWith(String prefijo);

    @EntityGraph(attributePaths = {"sesion", "ordenGenerada"})
    Optional<PreRegistrationTicket> findByCodigoTicketIgnoreCase(String codigoTicket);

    List<PreRegistrationTicket> findByEstadoOrderByFechaCreacionDesc(TicketStatusE estado);

}
