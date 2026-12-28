package io.github.xandergi.tasktracker.summarization.client;

import io.github.xandergi.tasktracker.summarization.config.GeminiClientConfiguration;
import io.github.xandergi.tasktracker.summarization.dto.GeminiRequestDto;
import io.github.xandergi.tasktracker.summarization.dto.GeminiResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class GeminiClientHttpTest {

    private MockRestServiceServer server;
    private GeminiClient geminiClient;
    private GeminiClient retryingGeminiClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com");

        server = MockRestServiceServer.bindTo(builder).build();

        RestClient client = new GeminiClientConfiguration()
                .restClient(builder, "https://generativelanguage.googleapis.com", "test-api-key");

        RetryTemplate retryTemplate = new GeminiClientConfiguration()
                .geminiRetryTemplate(Duration.ZERO, Duration.ZERO);

        geminiClient = new GeminiClient(client, "/v1beta/models/test-model:generateContent", new RetryTemplate(RetryPolicy.withMaxRetries(0)));

        retryingGeminiClient = new GeminiClient(client, "/v1beta/models/test-model:generateContent", retryTemplate);
    }

    @Test
    void generateSummary_parsesSuccessfulResponse() {
        String responseJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "Тестовый отчёт"
                          }
                        ],
                        "role": "model"
                      },
                      "finishReason": "STOP"
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andExpect(header("X-goog-api-key", "test-api-key"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value("system-test-prompt"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Напиши строку \"ТестовыйОтчет\" "))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        GeminiRequestDto request = GeminiRequestDto.of("system-test-prompt", "Напиши строку \"ТестовыйОтчет\" ");

        GeminiResponseDto response = geminiClient.generateSummary(request);

        assertThat(response.extractText()).contains("Тестовый отчёт");

        server.verify();
    }

    @Test
    void generateSummary_throwsOnServiceUnavailable() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        GeminiRequestDto request = GeminiRequestDto.of("system-test-prompt", "Напиши строку \"ТестовыйОтчет\" ");

        assertThatThrownBy(() -> geminiClient.generateSummary(request))
                .isInstanceOf(HttpServerErrorException.ServiceUnavailable.class);

        server.verify();
    }

    @Test
    void generateSummary_retriesAfter503AndReturnsSuccessfulResponse() {
        String responseJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "Тестовый отчёт"
                          }
                        ],
                        "role": "model"
                      },
                      "finishReason": "STOP"
                    }
                  ]
                }
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        GeminiRequestDto request = GeminiRequestDto.of("system-test-prompt", "Напиши строку \"ТестовыйОтчет\" ");

        GeminiResponseDto response = retryingGeminiClient.generateSummary(request);

        assertThat(response.extractText()).contains("Тестовый отчёт");

        server.verify();
    }

    @Test
    void generateSummary_stopsAfterFiveFailedAttempts() {
        server.expect(times(5), requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        GeminiRequestDto request = GeminiRequestDto.of("system-test-prompt", "Напиши строку \"ТестовыйОтчет\" ");

        assertThatThrownBy(() -> retryingGeminiClient.generateSummary(request))
                .isInstanceOf(HttpServerErrorException.ServiceUnavailable.class);

        server.verify();
    }

    @Test
    void generateSummary_doesNotRetryOnBadRequest() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        GeminiRequestDto request = GeminiRequestDto.of("system-test-prompt", "Напиши строку \"ТестовыйОтчет\" ");

        assertThatThrownBy(() -> retryingGeminiClient.generateSummary(request))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);

        server.verify();
    }
}