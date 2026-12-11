package com.int_solutions.sys.repository;

import com.int_solutions.sys.entity.chatbot.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findBySesion_SesionIdOrderByFechaEnvioAsc(Long sesionId);

    List<ChatMessage> findTop8BySesion_SesionIdOrderByFechaEnvioDesc(Long sesionId);

    int countBySesion_SesionId(Long sesionId);
}