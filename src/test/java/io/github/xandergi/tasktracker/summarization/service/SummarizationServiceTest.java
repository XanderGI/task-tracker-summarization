package io.github.xandergi.tasktracker.summarization.service;

import io.github.xandergi.tasktracker.summarization.client.GeminiClient;
import io.github.xandergi.tasktracker.summarization.config.MasterPromptProvider;
import io.github.xandergi.tasktracker.summarization.dto.GeminiRequestDto;
import io.github.xandergi.tasktracker.summarization.dto.GeminiResponseDto;
import io.github.xandergi.tasktracker.summarization.event.SummarizeStatusCode;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskItem;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskResponseEvent;
import io.github.xandergi.tasktracker.summarization.prompt.SummarizePromptBuilder;
import io.github.xandergi.tasktracker.summarization.service.impl.SummarizationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class SummarizationServiceTest {

    private static final String SYSTEM_PROMPT = "TEST-SYSTEM-PROMPT";

    @Mock
    private GeminiClient client;

    @Mock
    private MasterPromptProvider promptProvider;

    private final SummarizePromptBuilder promptBuilder = new SummarizePromptBuilder();
    private final UUID requestId = UUID.randomUUID();

    private SummarizationService summarizationService;

    @BeforeEach
    void setUp() {
        summarizationService = new SummarizationServiceImpl(promptBuilder, client, promptProvider);
        when(promptProvider.getPrompt()).thenReturn(SYSTEM_PROMPT);
    }

    @Test
    void summarize_whenGeminiReturnsValidText_returnsOkWithSameRequestId() {
        GeminiResponseDto response = responseWithText(
                "Итоговый отчет за день",
                new GeminiResponseDto.UsageMetadata(10, 20, 20)
        );

        when(client.generateSummary(any())).thenReturn(response);

        SummarizeTaskResponseEvent result = summarizationService.summarize(requestEvent());

        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.status()).isEqualTo(SummarizeStatusCode.OK);
        assertThat(result.text()).contains("Итоговый отчет за день");
    }

    @Test
    void summarize_whenCandidatesEmpty_returnsErrorWithNullTextAndSameRequestId() {
        GeminiResponseDto response = new GeminiResponseDto(List.of(), null);

        when(client.generateSummary(any())).thenReturn(response);

        SummarizeTaskResponseEvent result = summarizationService.summarize(requestEvent());

        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.status()).isEqualTo(SummarizeStatusCode.ERROR);
        assertThat(result.text()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   \n\t  "})
    void summarize_whenTextIsBlank_returnsErrorWithNullTextAndSameRequestId(String blankText) {
        GeminiResponseDto response = responseWithText(blankText, null);
        when(client.generateSummary(any())).thenReturn(response);

        SummarizeTaskResponseEvent result = summarizationService.summarize(requestEvent());

        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.status()).isEqualTo(SummarizeStatusCode.ERROR);
        assertThat(result.text()).isNull();
    }

    @Test
    void summarize_whenGeminiThrows_returnsErrorWithSameRequestId() {
        when(client.generateSummary(any())).thenThrow(new RuntimeException("LLM is shutdown"));

        SummarizeTaskResponseEvent result = summarizationService.summarize(requestEvent());

        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.status()).isEqualTo(SummarizeStatusCode.ERROR);
        assertThat(result.text()).isNull();
    }

    @Test
    void summarize_whenGeminiReturnsNull_returnsErrorAndDoesNotThrow() {
        when(client.generateSummary(any())).thenReturn(null);

        SummarizeTaskResponseEvent result = summarizationService.summarize(requestEvent());

        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.status()).isEqualTo(SummarizeStatusCode.ERROR);
        assertThat(result.text()).isNull();
    }

    @Test
    void summarize_whenUsageMetadataIsNull_stillReturnsOk() {
        GeminiResponseDto response = responseWithText("отчет без метаданных", null);

        when(client.generateSummary(any())).thenReturn(response);

        SummarizeTaskResponseEvent result = summarizationService.summarize(requestEvent());

        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.status()).isEqualTo(SummarizeStatusCode.OK);
        assertThat(result.text()).contains("отчет без метаданных");

    }

    @Test
    void summarize_buildsRequestWithPromptInSystemInstructionAndTasksInContents() {
        when(client.generateSummary(any())).thenReturn(responseWithText("OK", null));
        SummarizeTaskRequestEvent event = requestEvent();

        summarizationService.summarize(event);

        ArgumentCaptor<GeminiRequestDto> captor = ArgumentCaptor.forClass(GeminiRequestDto.class);

        verify(client).generateSummary(captor.capture());
        GeminiRequestDto sentRequest = captor.getValue();

        String systemPrompt = sentRequest.systemInstruction().parts().get(0).text();
        String userText = sentRequest.contents().get(0).parts().get(0).text();

        assertThat(systemPrompt).isEqualTo(SYSTEM_PROMPT);
        assertThat(userText).isEqualTo(promptBuilder.format(event));
        assertThat(userText).contains("Сделать отчёт", "Написать тесты");
        assertThat(userText).doesNotContain(SYSTEM_PROMPT);
        assertThat(systemPrompt).doesNotContain("Сделать отчёт");
    }

    private GeminiResponseDto responseWithText(String text, GeminiResponseDto.UsageMetadata usageMetadata) {
        GeminiResponseDto.Part part = new GeminiResponseDto.Part(text);
        GeminiResponseDto.Content content = new GeminiResponseDto.Content(List.of(part), "model");
        GeminiResponseDto.Candidate candidate = new GeminiResponseDto.Candidate(content, "STOP");

        return new GeminiResponseDto(List.of(candidate), usageMetadata);
    }

    private SummarizeTaskRequestEvent requestEvent() {
        SummarizeTaskItem completed = new SummarizeTaskItem(
                "Сделать отчёт", "Подготовить дневной отчёт", "2026-10-28T10:15:30+02:00");
        SummarizeTaskItem pending = new SummarizeTaskItem(
                "Написать тесты", null, "2026-10-27T09:00:00+02:00");

        return new SummarizeTaskRequestEvent(requestId, List.of(completed), List.of(pending));
    }
}