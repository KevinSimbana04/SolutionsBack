package com.int_solutions.sys.service.chatbotService;

import com.int_solutions.sys.entity.user.Customer;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;
@Component
public class ChatbotMenuHelper {

    public String construirMenuTexto() {
        String lista = Arrays.stream(ChatbotMenuOption.values())    
                .map(op -> op.getNumero() + ". " + op.getTitulo())
                .collect(Collectors.joining("\n"));
        return "Por favor, escribe el número de la opción que deseas realizar:\n" + lista;
    }

    public Optional<ChatbotMenuOption> detectar(String texto) {
        String limpio = texto.trim().toLowerCase();
        return Arrays.stream(ChatbotMenuOption.values())
                .filter(op -> op.getNumero().equals(limpio)
                        || limpio.contains(op.getTitulo().toLowerCase()))
                .findFirst();
    }

    public String construirMensajeGuia(ChatbotMenuOption opcion, Customer cliente) {
        return switch (opcion) {
            case CONSULTA_PROBLEMA -> "Has elegido: " + opcion.getTitulo()
                    + ".\nCuéntame qué tipo de equipo es, su marca y qué falla presenta para orientarte.";
            case PRE_REGISTRO -> cliente != null
                    ? "Has elegido: " + opcion.getTitulo() + ".\nComo ya verificamos tus datos ("
                    + cliente.getNombres() + ", cédula " + cliente.getIdentificacion()
                    + "), indícame únicamente: tipo de equipo, marca, modelo y la falla que presenta. "
                    + "Con eso te indicaré qué accesorios conviene traer y generaré tu ticket."
                    : "Has elegido: " + opcion.getTitulo()
                    + ".\nPor favor indícanos tu nombre completo, cédula/RUC, teléfono de 10 dígitos, correo, "
                    + "tipo de equipo, marca, modelo y la falla que presenta. "
                    + "Con eso te indicaré qué accesorios conviene traer y generaré tu ticket.";
            case ESTADO_ORDEN -> cliente != null
                    ? "Has elegido: " + opcion.getTitulo()
                    + ".\nIndícame el código de tu orden (ejemplo: OT-2026-0001) para revisarla con tu cédula "
                    + cliente.getIdentificacion() + "."
                    : "Has elegido: " + opcion.getTitulo()
                    + ".\nPor favor envíame tu código de orden (ejemplo: OT-2026-0001) y tu cédula/RUC.";
            case TRANSFERIR_ASESOR -> "Transfiriendo con un asesor humano...";
        };
    }
}
