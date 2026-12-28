package io.github.xandergi.tasktracker.summarization.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import javax.net.ssl.SSLException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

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

    @Bean
    public RetryTemplate geminiRetryTemplate(
            @Value("${gemini.retry.delay:5s}") Duration delayValue,
            @Value("${gemini.retry.jitter:500ms}") Duration jitterValue
    ) {
        RetryPolicy policy = RetryPolicy.builder()
                .predicate(this::isRetryable)
                .maxRetries(4)
                .delay(delayValue)
                .multiplier(2.0)
                .jitter(jitterValue)
                .maxDelay(Duration.ofMinutes(1))
                .build();

        return new RetryTemplate(policy);
    }

    private boolean isRetryable(Throwable error) {
        if (error instanceof RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            return switch (status) {
                case 408, 429, 500, 502, 503, 504 -> true;
                default -> false;
            };
        }

        if (error instanceof ResourceAccessException ex) {
            if (ex.contains(SSLException.class) || ex.contains(UnknownHostException.class)) {
                return false;
            }

            return ex.contains(HttpTimeoutException.class)
                    || ex.contains(SocketTimeoutException.class)
                    || ex.contains(ConnectException.class);
        }

        return false;
    }
}