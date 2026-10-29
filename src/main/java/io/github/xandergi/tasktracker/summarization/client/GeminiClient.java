package io.github.xandergi.tasktracker.summarization.client;

import io.github.xandergi.tasktracker.summarization.dto.GeminiRequestDto;
import io.github.xandergi.tasktracker.summarization.dto.GeminiResponseDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GeminiClient {
    private final RestClient restClient;
    private final String geminiUrlPath;

    public GeminiClient(
            RestClient restClient,
            @Value("${gemini.api.url}") String geminiUrlPath
    ) {
        this.restClient = restClient;
        this.geminiUrlPath = geminiUrlPath;
    }

    public GeminiResponseDto generateSummary(GeminiRequestDto request) {
        return restClient.post()
                .uri(geminiUrlPath)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(GeminiResponseDto.class);
    }
}