package com.example.stream.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class IncidentStreamController {

    private final ChatModel chatModel;

    public IncidentStreamController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping(
            value = "/api/v1/incident/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> streamIncident(
            @RequestParam String rawMessage,
            @RequestParam(defaultValue = "0.5") double temp,
            @RequestParam(defaultValue = "1000") int maxTokens,
            ServerHttpResponse response
    ) {
        validateOptions(temp, maxTokens);

        response.getHeaders().set("X-Accel-Buffering", "no");
        response.getHeaders().setCacheControl("no-cache");
        response.getHeaders().set("Connection", "keep-alive");

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .temperature(temp)
                .maxTokens(maxTokens)
                .build();

        Prompt prompt = new Prompt(
                "Phân tích sự cố logistics sau đây: " + rawMessage,
                options
        );

        return chatModel.stream(prompt)
                .map(this::extractContent)
                .filter(content -> !content.isEmpty())
                .map(this::toSseData)
                .onErrorResume(ex -> Flux.just(
                        "event: error\ndata: " + escapeSse(ex.getMessage()) + "\n\n"
                ));
    }

    private void validateOptions(double temp, int maxTokens) {
        if (Double.isNaN(temp) || Double.isInfinite(temp) || temp < 0 || temp > 2) {
            throw new IllegalArgumentException("temp must be between 0 and 2");
        }
        if (maxTokens < 1 || maxTokens > 100000) {
            throw new IllegalArgumentException("maxTokens must be between 1 and 100000");
        }
    }

    private String extractContent(ChatResponse response) {
        if (response == null || response.getResult() == null
                || response.getResult().getOutput() == null) {
            return "";
        }

        String content = response.getResult().getOutput().getText();
        return content == null ? "" : content;
    }

    private String toSseData(String content) {
        return "data: " + escapeSse(content) + "\n\n";
    }

    private String escapeSse(String value) {
        return value == null ? "Unknown streaming error"
                : value.replace("\r", "").replace("\n", " ");
    }
}
