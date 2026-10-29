package io.github.xandergi.tasktracker.summarization.service.impl;

import io.github.xandergi.tasktracker.summarization.client.GeminiClient;
import io.github.xandergi.tasktracker.summarization.config.MasterPromptProvider;
import io.github.xandergi.tasktracker.summarization.dto.GeminiRequestDto;
import io.github.xandergi.tasktracker.summarization.dto.GeminiResponseDto;
import io.github.xandergi.tasktracker.summarization.event.SummarizeStatusCode;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskResponseEvent;
import io.github.xandergi.tasktracker.summarization.prompt.SummarizePromptBuilder;
import io.github.xandergi.tasktracker.summarization.service.SummarizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummarizationServiceImpl implements SummarizationService {
    private final SummarizePromptBuilder promptBuilder;
    private final GeminiClient geminiClient;
    private final MasterPromptProvider promptProvider;

    @Override
    public SummarizeTaskResponseEvent summarize(SummarizeTaskRequestEvent event) {
        UUID requestId = event.requestId();
        Instant startTime = Instant.now();

        try {
            GeminiResponseDto response = executeGeminiCall(event);

            return response.extractText()
                    .map(text -> {
                        Duration duration = Duration.between(startTime, Instant.now());

                        log.info("Summarization SUCCESS! requestId={}, duration={}ms, total tokens={}",
                                requestId, duration.toMillis(), response.extractTotalTokens());

                        return new SummarizeTaskResponseEvent(requestId, SummarizeStatusCode.OK, text);
                    })
                    .orElseGet(() -> {
                        log.warn("Summarization FAILED (empty LLM response), requestId={}", requestId);

                        return createErrorEvent(requestId);
                    });

        } catch (Exception e) {
            Duration duration = Duration.between(startTime, Instant.now());
            log.error("Summarization FAILED! requestId={}, duration={}ms", requestId, duration.toMillis(), e);

            return createErrorEvent(requestId);
        }
    }

    private GeminiResponseDto executeGeminiCall(SummarizeTaskRequestEvent event) {
        String inputData = promptBuilder.format(event);
        String systemPrompt = promptProvider.getPrompt();

        GeminiRequestDto request = GeminiRequestDto.of(systemPrompt, inputData);

        return geminiClient.generateSummary(request);
    }

    private SummarizeTaskResponseEvent createErrorEvent(UUID requestId) {
        return new SummarizeTaskResponseEvent(requestId, SummarizeStatusCode.ERROR, null);
    }
}