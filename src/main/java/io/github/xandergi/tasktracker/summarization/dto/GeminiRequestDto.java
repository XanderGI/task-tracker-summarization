package io.github.xandergi.tasktracker.summarization.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeminiRequestDto(Content systemInstruction, List<Content> contents) {

    public record Content(List<Part> parts) {}

    public record Part(String text) {}

    public static GeminiRequestDto of(String systemPrompt, String prompt) {
        Content systemContent = new Content(List.of(new Part(systemPrompt)));
        Content userContent = new Content(List.of(new Part(prompt)));

        return new GeminiRequestDto(systemContent, List.of(userContent));
    }
}