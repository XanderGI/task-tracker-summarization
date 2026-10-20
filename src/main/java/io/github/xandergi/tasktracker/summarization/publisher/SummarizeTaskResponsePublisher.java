package io.github.xandergi.tasktracker.summarization.publisher;

import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskResponseEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SummarizeTaskResponsePublisher {
    private final KafkaTemplate<String, SummarizeTaskResponseEvent> kafkaTemplate;

    @Value("${app.kafka.topics.summarization-responses}")
    private String summarizeResponseTopic;

    public void send(SummarizeTaskResponseEvent event) {
        String key = event.requestId().toString();

        kafkaTemplate.send(summarizeResponseTopic, key, event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to send message! request id={}", key, exception);
                    } else {
                        log.info("Sent message: key={}, partition={}, offset={}",
                                result.getProducerRecord().key(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}