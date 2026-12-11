package com.int_solutions.sys.service.chatbotService;

import lombok.Getter;
import lombok.RequiredArgsConstructor;


@Getter
@RequiredArgsConstructor
public enum ChatbotMenuOption {

    CONSULTA_PROBLEMA("1", "Consulta rápida de problema de equipo", false),
    PRE_REGISTRO("2", "Realizar un pre-registro de equipo", false),
    ESTADO_ORDEN("3", "Consultar estado de una orden", false),
    TRANSFERIR_ASESOR("4", "Transferir con un asesor humano", true);

    private final String numero;
    private final String titulo;
    private final boolean requiereTransferencia;
}
