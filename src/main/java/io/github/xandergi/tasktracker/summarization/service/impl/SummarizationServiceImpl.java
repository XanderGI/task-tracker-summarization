package io.github.xandergi.tasktracker.summarization.service.impl;

import io.github.xandergi.tasktracker.summarization.event.SummarizeStatusCode;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskResponseEvent;
import io.github.xandergi.tasktracker.summarization.service.SummarizationService;
import org.springframework.stereotype.Service;

@Service
public class SummarizationServiceImpl implements SummarizationService {

    @Override
    public SummarizeTaskResponseEvent summarize(SummarizeTaskRequestEvent event) {
        return new SummarizeTaskResponseEvent(event.requestId(), SummarizeStatusCode.OK, "correct-summary text");
    }
}