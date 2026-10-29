package io.github.xandergi.tasktracker.summarization.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class GeminiClientConfiguration {
    public static final String X_GOOG_API_KEY_HEADER = "X-goog-api-key";

    @Bean
    public RestClient restClient(
            RestClient.Builder restClientBuilder,
            @Value("${gemini.api.base-url}") String geminiUrl,
            @Value("${gemini.api.key}") String apiKey
    ) {
        return restClientBuilder
                .baseUrl(geminiUrl)
                .defaultHeader(X_GOOG_API_KEY_HEADER, apiKey)
                .build();
    }
}