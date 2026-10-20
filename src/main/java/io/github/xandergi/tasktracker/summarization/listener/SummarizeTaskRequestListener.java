package io.github.xandergi.tasktracker.summarization.listener;

import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskResponseEvent;
import io.github.xandergi.tasktracker.summarization.publisher.SummarizeTaskResponsePublisher;
import io.github.xandergi.tasktracker.summarization.service.SummarizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SummarizeTaskRequestListener {
    private final SummarizeTaskResponsePublisher publisher;
    private final SummarizationService summarizationService;

    @KafkaListener(topics = "${app.kafka.topics.summarization-requests}")
    public void handle(SummarizeTaskRequestEvent event) {
        int totalSize = event.completedTasks().size() + event.pendingTasks().size();

        log.info("request id: {}, count of tasks={}", event.requestId(), totalSize);

        SummarizeTaskResponseEvent response = summarizationService.summarize(event);

        publisher.send(response);
    }
}