package com.int_solutions.sys.dto.chatbotDto;

import com.int_solutions.sys.entity.chatbot.ChatSessionStatusE;

import java.time.LocalDate;

public record ChatSessionFilterDto(
        LocalDate fechaInicio,
        LocalDate fechaFin,
        ChatSessionStatusE estado,
        String busqueda
) {
}