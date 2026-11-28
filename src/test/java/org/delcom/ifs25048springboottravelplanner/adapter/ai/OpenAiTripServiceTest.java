package org.delcom.ifs25048springboottravelplanner.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25048springboottravelplanner.domain.entity.TravelStyle;
import org.delcom.ifs25048springboottravelplanner.domain.exception.AiGenerationException;
import org.junit.jupiter.api.*;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class OpenAiTripServiceTest {
    private final ObjectMapper json = JsonMapper.builder().build();
    private HttpServer server;
    private String base;
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> received = new AtomicReference<>();
    private static final String PROMPT = "Bali 10-12 Juli 2027, hemat";

    @BeforeEach void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        base = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }
    @AfterEach void stop() { server.stop(0); }

    private Map<String,Object> valid() {
        return new LinkedHashMap<>(Map.of("destination","Bali","startDate","2027-07-10",
                "endDate","2027-07-12","style","BUDGET","summary","Wisata alam",
                "itinerary","Hari 1: Ubud\nHari 2: Kuliner\nHari 3: Pulang",
                "estimatedBudget",2500000,"packingList","Pakaian\nAir minum","tips","Estimasi satu orang"));
    }
    private String envelope(Object draft) {
        return json.writeValueAsString(Map.of("choices",List.of(Map.of("message",
                Map.of("content",json.writeValueAsString(draft)),"finish_reason","stop"))));
    }
    private void serve(int status, String body, long delay) {
        server.createContext("/v1/chat/completions", exchange -> {
            try {
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                received.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
                if (delay > 0) Thread.sleep(delay);
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            catch (java.io.IOException ignored) { /* Client may cancel on timeout. */ }
            finally { exchange.close(); }
        });
        server.start();
    }
    private OpenAiTripService service() { return new OpenAiTripService(base,"test-key","test-model",Duration.ofSeconds(5),true); }

    @Test void validDraftAndRequest() throws Exception {
        serve(200,envelope(valid()),0);
        var trip = service().generateTrip(PROMPT);
        assertEquals("Bali",trip.destination());
        assertEquals(LocalDate.of(2027,7,10),trip.startDate());
        assertEquals(TravelStyle.BUDGET,trip.style());
        assertEquals(new BigDecimal("2500000"),trip.estimatedBudget());
        assertEquals("Bearer test-key",authorization.get());
        Map<?,?> req = json.readValue(received.get(),Map.class);
        assertEquals("test-model",req.get("model"));
        var messages = (List<?>)req.get("messages");
        assertEquals(PROMPT,((Map<?,?>)messages.get(1)).get("content"));
    }
    @Test void fullEndpointNotDuplicated() throws Exception {
        serve(200,envelope(valid()),0);
        assertEquals("Bali",new OpenAiTripService(base+"/chat/completions/","test-key","test-model",Duration.ofSeconds(5),true).generateTrip(PROMPT).destination());
    }
    @Test void unauthorized() { serve(401,"{}",0); assertTrue(assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)).getMessage().contains("401")); }
    @Test void rateLimited() { serve(429,"{}",0); assertTrue(assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)).getMessage().contains("429")); }
    @Test void providerUnavailable() { serve(500,"{}",0); assertTrue(assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)).getMessage().contains("500")); }
    @Test void invalidJson() { serve(200,"not json",0); assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)); }
    @Test void errorObject() { serve(200,envelope(Map.of("error","missing dates")),0); assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)); }
    @Test void missingField() { var d=valid(); d.remove("packingList"); serve(200,envelope(d),0); assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)); }
    @Test void fractionalBudget() { var d=valid(); d.put("estimatedBudget",2.5); serve(200,envelope(d),0); assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)); }
    @Test void incompleteItinerary() { var d=valid(); d.put("itinerary","Hari 1: Ubud"); serve(200,envelope(d),0); assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)); }
    @Test void timeout() { serve(200,envelope(valid()),800); var s=new OpenAiTripService(base,"test-key","test-model",Duration.ofMillis(100),true); assertThrows(AiGenerationException.class,()->s.generateTrip(PROMPT)); }
    @Test void missingConfiguration() { assertThrows(AiGenerationException.class,()->new OpenAiTripService("https://example.com/v1","","test-model").generateTrip(PROMPT)); }
    @Test void insecureEndpointRejected() { assertThrows(AiGenerationException.class,()->new OpenAiTripService(base,"test-key","test-model").generateTrip(PROMPT)); }
    @Test void oversizedResponse() { serve(200,"x".repeat(1_048_577),0); assertThrows(AiGenerationException.class,()->service().generateTrip(PROMPT)); }
}
