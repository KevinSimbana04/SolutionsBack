package com.int_solutions.sys.service.chatbotService;

import com.int_solutions.sys.dto.chatbotDto.ChatMessageResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class ChatSseService {

    private static final long TIMEOUT_MS = 30 * 60 * 1000L;

    private final Map<String, List<SseEmitter>> sesionEmitters = new ConcurrentHashMap<>();
    private final List<SseEmitter> bandejaEmitters = new CopyOnWriteArrayList<>();

    public SseEmitter suscribirSesion(String codigoSesion) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        sesionEmitters.computeIfAbsent(codigoSesion, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> removerDeSesion(codigoSesion, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        enviarEventoSeguro(emitter, "conectado", "ok");
        return emitter;
    }

    public SseEmitter suscribirBandeja() {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        bandejaEmitters.add(emitter);

        Runnable cleanup = () -> bandejaEmitters.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        enviarEventoSeguro(emitter, "conectado", "ok");
        return emitter;
    }

    public void emitirMensaje(String codigoSesion, ChatMessageResponseDto mensaje) {
        List<SseEmitter> lista = sesionEmitters.get(codigoSesion);
        if (lista == null) return;

        for (SseEmitter emitter : lista) {
            if (!enviarEventoSeguro(emitter, "nuevo-mensaje", mensaje)) {
                removerDeSesion(codigoSesion, emitter);
            }
        }
    }

    public void emitirActualizacionBandeja(String tipoEvento, Long sesionId) {
        Map<String, Object> payload = Map.of("tipo", tipoEvento, "sesionId", sesionId);
        for (SseEmitter emitter : bandejaEmitters) {
            if (!enviarEventoSeguro(emitter, "bandeja-actualizada", payload)) {
                bandejaEmitters.remove(emitter);
            }
        }
    }

    private boolean enviarEventoSeguro(SseEmitter emitter, String nombreEvento, Object data) {
        try {
            emitter.send(SseEmitter.event().name(nombreEvento).data(data));
            return true;
        } catch (IOException | IllegalStateException e) {
            emitter.complete();
            return false;
        }
    }

    private void removerDeSesion(String codigoSesion, SseEmitter emitter) {
        List<SseEmitter> lista = sesionEmitters.get(codigoSesion);
        if (lista != null) {
            lista.remove(emitter);
            if (lista.isEmpty()) {
                sesionEmitters.remove(codigoSesion);
            }
        }
    }
}
