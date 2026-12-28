package com.cartmind;

import com.cartmind.exception.AiExtractionException;
import com.cartmind.ai.GeminiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

class GeminiClientTest {

    private MockRestServiceServer server;
    private GeminiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new GeminiClient(builder, "test-key", "test-model");
    }

    @Test
    void sendsApiKeyHeaderAndParsesResponse() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess("{\"candidates\":[]}", MediaType.APPLICATION_JSON));

        assertThat(client.generateContent(Map.of("contents", List.of())).has("candidates")).isTrue();
        server.verify();
    }

    @Test
    void mapsRateLimitToFriendlyException() {
        server.expect(requestTo(containsString("generateContent"))).andRespond(withTooManyRequests());

        assertThatThrownBy(() -> client.generateContent(Map.of()))
                .isInstanceOf(AiExtractionException.class)
                .hasMessageContaining("rate limit");
    }
}