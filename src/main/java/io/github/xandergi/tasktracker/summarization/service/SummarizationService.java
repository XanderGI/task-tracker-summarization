package io.github.xandergi.tasktracker.summarization.service;

import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskRequestEvent;
import io.github.xandergi.tasktracker.summarization.event.SummarizeTaskResponseEvent;

public interface SummarizationService {

    SummarizeTaskResponseEvent summarize(SummarizeTaskRequestEvent event);
}