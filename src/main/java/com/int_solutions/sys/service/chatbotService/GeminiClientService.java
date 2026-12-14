package com.int_solutions.sys.service.chatbotService;

import com.int_solutions.sys.service.chatbotService.tools.ChatbotTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class GeminiClientService {

    private final RestClient restClient;

    @Value("${app.gemini.api-key:}")
    private String apiKey;

    @Value("${app.gemini.model:gemini-2.5-flash}")
    private String model;

    @Value("${app.gemini.url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String baseUrl;

    private final List<ChatbotTool> tools;

    @Autowired
    public GeminiClientService(List<ChatbotTool> tools) {
        this.tools = tools;
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(12));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }


    public GeminiTurnResult generarTurno(String systemPrompt, List<?> historial) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("GEMINI_API_KEY no configurada.");
            return null;
        }

        Map<String, Object> body = Map.of(
                "system_instruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", historial,
                "tools", construirHerramientas(),
                "generationConfig", Map.of(
                        "temperature", 0.3,
                        "maxOutputTokens", 1024,
                        "thinkingConfig", Map.of("thinkingBudget", 0)
                )
        );

        try {
            GeminiResponse response = restClient.post()
                    .uri(baseUrl + "/" + model + ":generateContent?key=" + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(GeminiResponse.class);

            if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
                return null;
            }
            Content content = response.candidates().getFirst().content();
            if (content == null || content.parts() == null || content.parts().isEmpty()) {
                return null;
            }

            for (Part part : content.parts()) {
                if (part.functionCall() != null) {
                    var modelPart = new HashMap<String, Object>();
                    modelPart.put("functionCall", part.functionCall());
                    if (part.thoughtSignature() != null) {
                        modelPart.put("thoughtSignature", part.thoughtSignature());
                    }
                    return new GeminiTurnResult(
                            null,
                            part.functionCall().name(),
                            part.functionCall().args(),
                            modelPart
                    );
                }
            }
            return new GeminiTurnResult(content.parts().getFirst().text(), null, null, null);
        } catch (Exception e) {
            log.error("Error al consultar la API de Gemini: {}", e.getMessage());
            return null;
        }
    }

    private List<?> construirHerramientas() {
        var declaraciones = tools.stream()
                .map(ChatbotTool::getDeclaration)
                .toList();
        return List.of(Map.of("functionDeclarations", declaraciones));
    }

    public record GeminiTurnResult(String text, String functionName, Map<String, Object> args, Object rawModelPart) {
        public boolean esLlamadaFuncion() {
            return functionName != null && !functionName.isBlank();
        }
    }

    private record GeminiResponse(List<Candidate> candidates) {}
    private record Candidate(Content content) {}
    private record Content(List<Part> parts) {}
    private record Part(String text, FunctionCall functionCall, String thoughtSignature) {}
    private record FunctionCall(String name, Map<String, Object> args) {}
}