package io.github.xandergi.tasktracker.summarization.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeminiResponseDto(List<Candidate> candidates, UsageMetadata usageMetadata) {

    public record Candidate(Content content, String finishReason) {}

    public record Content(List<Part> parts, String role) {}

    public record Part(String text) {}

    public record UsageMetadata(
            int promptTokenCount,
            int candidatesTokenCount,
            int totalTokenCount
    ) {}

    public int extractTotalTokens() {
        return usageMetadata != null ?
                usageMetadata.totalTokenCount : -1;
    }

    public Optional<String> extractText() {
        return Optional.ofNullable(candidates)
                .flatMap(list -> list.stream().findFirst())
                .map(Candidate::content)
                .map(Content::parts)
                .map(parts -> parts.stream()
                        .map(Part::text)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(""))
                )
                .map(String::trim)
                .filter(text -> !text.isEmpty());
    }
}