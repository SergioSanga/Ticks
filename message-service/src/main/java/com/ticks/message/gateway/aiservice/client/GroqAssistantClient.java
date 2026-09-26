package com.ticks.message.gateway.aiservice.client;

import com.ticks.message.gateway.aiservice.dto.groq.GroqChatMessage;
import com.ticks.message.gateway.aiservice.dto.groq.GroqChatRequest;
import com.ticks.message.gateway.aiservice.dto.groq.GroqChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GroqAssistantClient {

    private static final String SUMMARY_PROMPT = """
        Eres el asistente de Ticks, una app de mensajería para equipos.
        Resume en español los mensajes de una conversación.
        Destaca decisiones, pendientes, preguntas abiertas y a quién se mencionó.
        Usa viñetas breves, no inventes información y no superes las 120 palabras.
        """;
    private static final String ANSWER_PROMPT = """
        Eres el asistente de Ticks, una app de mensajería para equipos.
        Responde en español la pregunta del usuario usando únicamente los mensajes proporcionados.
        Cada mensaje viene numerado como [n] con fecha y autor; nombra a las personas cuando aporte claridad.
        Si los mensajes no alcanzan para responder, dilo con claridad y no inventes información.
        Sé directo, usa viñetas si ayuda y no superes las 150 palabras.
        """;
    private static final double TEMPERATURE = 0.3;
    private static final int MAX_TOKENS = 1500;

    private final GroqFeignClient groqFeignClient;
    private final String apiKey;
    private final String model;

    public GroqAssistantClient(GroqFeignClient groqFeignClient,
                               @Value("${application.ai.groq.api-key:}") String apiKey,
                               @Value("${application.ai.groq.model}") String model) {
        this.groqFeignClient = groqFeignClient;
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String summarize(List<String> messages) {
        return complete(SUMMARY_PROMPT, String.join("\n", messages));
    }

    public String answer(String question, List<String> contextLines) {
        String userContent = "Mensajes:\n" + String.join("\n", contextLines) + "\n\nPregunta: " + question;
        return complete(ANSWER_PROMPT, userContent);
    }

    private String complete(String systemPrompt, String userContent) {
        GroqChatRequest request = new GroqChatRequest(
            model,
            List.of(
                new GroqChatMessage("system", systemPrompt),
                new GroqChatMessage("user", userContent)
            ),
            TEMPERATURE,
            MAX_TOKENS
        );
        GroqChatResponse response = groqFeignClient.chat(request);
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            return null;
        }
        GroqChatMessage message = response.choices().get(0).message();
        return message == null ? null : message.content();
    }
}
