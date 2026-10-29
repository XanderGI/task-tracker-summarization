package io.github.xandergi.tasktracker.summarization.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class MasterPromptProvider {

    private final String promptText;

    public MasterPromptProvider(
            @Value("classpath:prompt/daily-report-master-prompt.txt") Resource resource
    ) {
        try {
            this.promptText = resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Critical error: The master prompt could not be read when starting the application!", e);
        }
    }

    public String getPrompt() {
        return promptText;
    }
}