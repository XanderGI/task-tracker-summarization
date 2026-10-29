package io.github.xandergi.tasktracker.summarization.prompt;

import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskItem;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class SummarizePromptBuilderTest {

    private final SummarizePromptBuilder builder = new SummarizePromptBuilder();
    private UUID requestId;

    @BeforeEach
    void setUp() {
        requestId = UUID.randomUUID();
    }

    @Test
    void onlyPending_hasNoCompletedSection_andValidCounters() {
        SummarizeTaskItem pendingTask = new SummarizeTaskItem(
                "Купить молоко",
                "2 литра",
                "2026-10-14T10:00:00+03:00"
        );

        SummarizeTaskRequestEvent event = new SummarizeTaskRequestEvent(
                requestId,
                List.of(),
                List.of(pendingTask)
        );

        String result = builder.format(event);

        assertThat(result).contains("Задачи, выполненные за сутки (0):");
        assertThat(result).contains("задач нет");
        assertThat(result).contains("Невыполненные задачи (1):");

        assertThat(result).doesNotContain("завершена:");

        assertThat(result)
                .contains("Купить молоко")
                .contains("создана: 14.10.2026 10:00")
                .contains("2 литра");
    }

    @Test
    void format_whenTextIsNull_doesNotPrintNull() {
        SummarizeTaskItem taskWithNullText = new SummarizeTaskItem(
                "Купить молоко",
                null,
                "2026-10-16T10:00:00+03:00"
        );

        SummarizeTaskRequestEvent event = new SummarizeTaskRequestEvent(
                requestId,
                List.of(),
                List.of(taskWithNullText)
        );

        String result = builder.format(event);

        assertThat(result)
                .contains("Купить молоко")
                .doesNotContain("null");
    }

    @Test
    void format_withMultipleTasks_calculatesCountersCorrectly() {
        List<SummarizeTaskItem> completed = List.of(
                new SummarizeTaskItem("Задача 1", "Описание 1", "2026-10-16T11:00:00+03:00"),
                new SummarizeTaskItem("Задача 2", "Описание 2", "2026-10-16T12:00:00+03:00")
        );

        List<SummarizeTaskItem> pending = List.of(
                new SummarizeTaskItem("Задача 3", "Описание 3", "2026-10-16T13:00:00+03:00")
        );

        SummarizeTaskRequestEvent event = new SummarizeTaskRequestEvent(requestId, completed, pending);

        String result = builder.format(event);

        assertThat(result).contains("Задачи, выполненные за сутки (2):");
        assertThat(result).contains("Невыполненные задачи (1):");
    }
}