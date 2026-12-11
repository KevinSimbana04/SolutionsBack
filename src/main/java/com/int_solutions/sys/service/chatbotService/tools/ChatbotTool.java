package com.int_solutions.sys.service.chatbotService.tools;

import java.util.Map;

public interface ChatbotTool {
    String getName();
    Map<String, Object> getDeclaration();
    Map<String, Object> execute(String codigoSesion, Map<String, Object> args);

    default String obtenerTexto(Map<String, Object> args, String clave) {
        if (args == null || args.get(clave) == null) return "";
        return String.valueOf(args.get(clave)).trim();
    }
}
