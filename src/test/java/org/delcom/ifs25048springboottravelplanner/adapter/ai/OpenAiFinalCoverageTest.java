package org.delcom.ifs25048springboottravelplanner.adapter.ai;

import org.delcom.ifs25048springboottravelplanner.domain.exception.AiGenerationException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class OpenAiFinalCoverageTest {
    private static final String PROMPT = "Bali 10 Juli 2027";
    private static final String ENDPOINT = "https://example.invalid/v1";
    private final JsonMapper json = JsonMapper.builder().build();

    private Map<String,Object> draft() {
        return new HashMap<>(Map.of("destination","Bali","startDate","2027-07-10",
                "endDate","2027-07-10","style","BUDGET","summary","Wisata alam",
                "itinerary","Hari 1: Ubud","estimatedBudget",2500000,"packingList","Water","tips","Estimate"));
    }
    private String envelope(Map<String,Object> d, String reason) {
        return json.writeValueAsString(Map.of("choices",List.of(Map.of("message",
                Map.of("content",json.writeValueAsString(d)),"finish_reason",reason))));
    }
    private OpenAiTripService service(String endpoint,String key,String model,boolean allowLocal) {
        return new OpenAiTripService(endpoint,key,model,Duration.ofSeconds(5),allowLocal);
    }
    @SuppressWarnings("unchecked")
    private HttpClient clientWithResponse(int status,String body) {
        HttpClient client = mock(HttpClient.class);
        HttpResponse<byte[]> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body.getBytes(StandardCharsets.UTF_8));
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any()))
            .thenReturn(CompletableFuture.completedFuture(response));
        return client;
    }
    private OpenAiTripService withClient(HttpClient client) {
        // Mock only client construction; all validation, HTTP request building and parsing stay real.
        var builder = mock(HttpClient.Builder.class, RETURNS_SELF);
        when(builder.build()).thenReturn(client);
        try(var factory = mockStatic(HttpClient.class)) {
            factory.when(HttpClient::newBuilder).thenReturn(builder);
            return service(ENDPOINT,"test-key","test-model",true);
        }
    }
    private void invalidResponse(String body) {
        var s=withClient(clientWithResponse(200,body));
        assertEquals("AI returned invalid JSON or an incomplete travel plan.",
            assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT)).getMessage());
    }
    @Test void rejectsInvalidPromptsWithoutNetwork() {
        var s=service(ENDPOINT,"test-key","test-model",false);
        for(String prompt : Arrays.asList(null,"   ","x".repeat(2001)))
            assertTrue(assertThrows(AiGenerationException.class,()->s.generateTrip(prompt)).getMessage().contains("1-2000"));
    }
    @Test void rejectsMissingEndpointKeyAndModel() {
        for(var s : List.of(service(null,"test-key","test-model",false),
                service(ENDPOINT," CHANGE_ME ","test-model",false),
                service(ENDPOINT,"test-key"," ",false)))
            assertTrue(assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT)).getMessage().contains("Configure OPENAI"));
    }
    @Test void rejectsUnsafeUris() {
        for(String url: List.of("http://localhost/v1","https:/v1","https://user@example.invalid/v1",
                "https://example.invalid/v1?q=1","https://example.invalid/v1#fragment","https://bad host/v1")) {
            var s=service(url,"test-key","test-model",true);
            assertTrue(assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT)).getMessage().contains("valid HTTPS"),url);
        }
    }
    @Test void handlesNonSuccessStatusesAndValidHttps() throws Exception {
        for(int status : new int[]{199,400,403,404}) {
            var s=withClient(clientWithResponse(status,"{}"));
            var ex=assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT));
            assertTrue(ex.getMessage().contains("HTTP "+status));
        }
        assertEquals("Bali",withClient(clientWithResponse(201,envelope(draft(),"stop"))).generateTrip(PROMPT).destination());
    }
    @Test void rejectsMalformedEnvelope() {
        for(String body: List.of("{}","{\"choices\":[]}","{\"choices\":[42]}","{\"choices\":[{}]}")) invalidResponse(body);
    }
    @Test void rejectsTruncatedFilteredAndWrongFieldTypes() {
        invalidResponse(envelope(draft(),"length"));
        invalidResponse(envelope(draft(),"content_filter"));
        var bad=draft(); bad.put("estimatedBudget","2500000"); invalidResponse(envelope(bad,"stop"));
        bad=draft(); bad.put("destination","   "); invalidResponse(envelope(bad,"stop"));
    }
    @Test void invalidHeaderProducesSafeError() {
        var s=service(ENDPOINT,"bad\nheader","test-model",false);
        assertEquals("AI response or configuration is invalid.",assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT)).getMessage());
    }
    @Test void interruptionCancelsPendingRequestAndPreservesInterrupt() throws Exception {
        var client=mock(HttpClient.class);
        CompletableFuture<HttpResponse<byte[]>> pending=new CompletableFuture<>();
        when(client.sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any())).thenReturn(pending);
        var s=withClient(client);
        try {
            Thread.currentThread().interrupt();
            assertEquals("AI request interrupted.",assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT)).getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
            assertTrue(pending.isCancelled());
        } finally { Thread.interrupted(); }
    }
    @Test void subscriberErrorPropagatesAsSafeConnectionError() {
        var client=mock(HttpClient.class);
        var cause=new java.io.IOException("private transport detail");
        when(client.sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any()))
            .thenAnswer(invocation -> {
                HttpResponse.BodyHandler<byte[]> handler=invocation.getArgument(1);
                var subscriber=handler.apply(mock(HttpResponse.ResponseInfo.class));
                subscriber.onSubscribe(mock(Flow.Subscription.class));
                subscriber.onError(cause);
                var result=new CompletableFuture<HttpResponse<byte[]>>();
                subscriber.getBody().whenComplete((body,error)->{
                    if(error!=null) result.completeExceptionally(error);
                    else result.completeExceptionally(new AssertionError("Expected subscriber failure"));
                });
                return result;
            });
        var ex=assertThrows(AiGenerationException.class,()->withClient(client).generateTrip(PROMPT));
        assertEquals("AI connection failed, timed out, or response was too large.",ex.getMessage());
    }
}
