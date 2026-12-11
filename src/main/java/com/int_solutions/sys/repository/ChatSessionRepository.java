package com.int_solutions.sys.repository;

import com.int_solutions.sys.entity.chatbot.ChatSession;
import com.int_solutions.sys.entity.chatbot.ChatSessionStatusE;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long>, JpaSpecificationExecutor<ChatSession> {
    @EntityGraph(attributePaths = {"cliente", "administrativoAsignado", "ticketPreRegistro"})
    Optional<ChatSession> findByCodigoSesion(String codigoSesion);

    @EntityGraph(attributePaths = {"cliente", "administrativoAsignado", "ticketPreRegistro", "mensajes"})
    Optional<ChatSession> findWithDetalleBySesionId(Long sesionId);

    @EntityGraph(attributePaths = {"cliente", "administrativoAsignado", "ticketPreRegistro"})
    List<ChatSession> findByEstadoInOrderByFechaUltimoMensajeDesc(Collection<ChatSessionStatusE> estados);

    @Override
    @EntityGraph(attributePaths = {"cliente", "administrativoAsignado", "ticketPreRegistro"})
    List<ChatSession> findAll(Specification<ChatSession> spec, Sort sort);
}