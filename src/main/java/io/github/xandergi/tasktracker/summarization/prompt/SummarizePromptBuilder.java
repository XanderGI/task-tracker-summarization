package io.github.xandergi.tasktracker.summarization.prompt;

import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskItem;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class SummarizePromptBuilder {

    private final DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public String format(SummarizeTaskRequestEvent event) {
        StringBuilder sb = new StringBuilder();

        String completedTaskHeader = "Задачи, выполненные за сутки (%d):"
                .formatted(event.completedTasks().size());

        String pendingTaskHeader = "Невыполненные задачи (%d):"
                .formatted(event.pendingTasks().size());


        appendSection(sb, completedTaskHeader, "завершена:", event.completedTasks());
        appendSection(sb, pendingTaskHeader, "создана:", event.pendingTasks());

        return sb.toString();
    }

    private void appendSection(StringBuilder sb, String header, String label, List<SummarizeTaskItem> tasks) {
        sb.append(header).append("\n");

        if (tasks.isEmpty()) {
            sb.append("\t").append("задач нет").append("\n\n");
            return;
        }

        for (SummarizeTaskItem task : tasks) {
            OffsetDateTime offsetTime = OffsetDateTime.parse(task.timestamp(), DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            String readableTime = outputFormatter.format(offsetTime);

            sb.append(task.title())
                    .append(" (").append(label).append(" ")
                    .append(readableTime)
                    .append(")\n");

            if (task.text() != null && !task.text().isBlank()) {
                sb.append("\t").append(task.text()).append("\n");
            }

            sb.append("\n");
        }

        sb.append("\n");
    }
}