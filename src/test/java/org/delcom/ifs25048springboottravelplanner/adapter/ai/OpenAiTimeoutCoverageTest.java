package org.delcom.ifs25048springboottravelplanner.adapter.ai;

import org.delcom.ifs25048springboottravelplanner.domain.exception.AiGenerationException;
import org.junit.jupiter.api.Test;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class OpenAiTimeoutCoverageTest {
    @Test void pendingRequestTimesOutAndIsCancelled() {
        var client = mock(HttpClient.class);
        var builder = mock(HttpClient.Builder.class, RETURNS_SELF);
        when(builder.build()).thenReturn(client);
        CompletableFuture<HttpResponse<byte[]>> pending = new CompletableFuture<>();
        when(client.sendAsync(any(HttpRequest.class),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any()))
                .thenReturn(pending);
        OpenAiTripService service;
        try (var factory = mockStatic(HttpClient.class)) {
            factory.when(HttpClient::newBuilder).thenReturn(builder);
            service = new OpenAiTripService("https://example.invalid/v1", "test-key",
                    "test-model", Duration.ofMillis(20), false);
        }
        var ex = assertThrows(AiGenerationException.class,
                () -> service.generateTrip("Bali 10 Juli 2027"));
        assertEquals("AI request timed out. Please retry manually.", ex.getMessage());
        assertTrue(pending.isCancelled());
        verify(client).sendAsync(any(HttpRequest.class),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());
    }
}
