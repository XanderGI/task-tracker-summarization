package io.github.xandergi.tasktracker.summarization.event;

public record SummarizeTaskItem(
        String title,
        String text,
        String timestamp
) {
}