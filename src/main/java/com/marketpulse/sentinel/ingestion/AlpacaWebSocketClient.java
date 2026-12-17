package com.marketpulse.sentinel.ingestion;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import tools.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import tools.jackson.databind.JsonNode;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CompletableFuture;
import com.marketpulse.sentinel.parser.AlpacaTradeParser;
import com.marketpulse.sentinel.model.MarketEvent;
import java.time.Instant;
import com.marketpulse.sentinel.processing.PartitionedEventQueue;
import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.anomaly.StaleFeedDetector;
import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;

public class AlpacaWebSocketClient {

    private static final String URL = "wss://stream.data.alpaca.markets/v2/iex";
    private final String apiKey;
    private final String apiSecret;
    private final Set<String> symbols;
    private final PartitionedEventQueue queue;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final AlpacaTradeParser tradeParser = new AlpacaTradeParser();
    private final MarketMetrics metrics;
    private final StaleFeedDetector staleFeedDetector;
    private FeedHealthMonitor healthMonitor;

    public AlpacaWebSocketClient(
            PartitionedEventQueue queue,
            MarketMetrics metrics,
            StaleFeedDetector staleFeedDetector,
            Set<String> symbols) {
        this.queue = queue;
        this.metrics = metrics;
        this.apiKey = System.getenv("ALPACA_API_KEY");
        this.apiSecret = System.getenv("ALPACA_API_SECRET");
        this.staleFeedDetector = staleFeedDetector;
        this.symbols = Set.copyOf(
                Objects.requireNonNull(symbols));

        if (this.symbols.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one stock symbol is required");
        }
        if (apiKey == null || apiKey.isBlank()
                || apiSecret == null || apiSecret.isBlank()) {
            throw new IllegalStateException(
                    "Alpaca credentials are missing");
        }
    }

    public WebSocket connect() {
        markConnecting();
        return httpClient.newWebSocketBuilder()
                .buildAsync(
                        URI.create(URL),
                        new WebSocket.Listener() {

                            private final StringBuilder buffer = new StringBuilder();

                            @Override
                            public void onOpen(WebSocket webSocket) {
                                System.out.println("WebSocket opened");
                                webSocket.request(1);
                            }

                            @Override
                            public CompletionStage<?> onText(
                                    WebSocket webSocket,
                                    CharSequence data,
                                    boolean last) {

                                Instant receivedTime = Instant.now();

                                buffer.append(data);

                                if (last) {
                                    String message = buffer.toString();
                                    buffer.setLength(0);

                                    try {
                                        handleMessage(webSocket, message, receivedTime);
                                    } catch (RuntimeException e) {
                                        System.err.println(
                                                "Message processing failed: " + e.getMessage());
                                    }
                                }

                                webSocket.request(1);

                                return CompletableFuture.completedFuture(null);
                            }

                            @Override
                            public void onError(
                                    WebSocket webSocket,
                                    Throwable error) {

                                markDisconnected();

                                System.err.println(
                                        "Connection error: " + error.getMessage());
                            }

                            @Override
                            public CompletionStage<?> onClose(
                                    WebSocket webSocket,
                                    int statusCode,
                                    String reason) {
                                markDisconnected();
                                System.out.println("Connection closed: " + statusCode);

                                return CompletableFuture.completedFuture(null);
                            }
                        })
                .join();
    }

    private String createAuthMessage() {
        return objectMapper.writeValueAsString(
                Map.of(
                        "action", "auth",
                        "key", apiKey,
                        "secret", apiSecret));

    }

    private String createSubscriptionMessage() {
        return objectMapper.writeValueAsString(
                Map.of(
                        "action", "subscribe",
                        "trades", symbols));
    }

    public void setHealthMonitor(
            FeedHealthMonitor healthMonitor) {

        this.healthMonitor = Objects.requireNonNull(healthMonitor);
    }

    private void markConnecting() {

        if (healthMonitor != null) {
            symbols.forEach(
                    healthMonitor::markConnecting);
        }
    }

    private void markDisconnected() {

        if (healthMonitor != null) {
            symbols.forEach(
                    healthMonitor::markDisconnected);
        }
    }

    private void handleMessage(
            WebSocket webSocket,
            String message,
            Instant receivedTime) {

        JsonNode events = objectMapper.readTree(message);

        for (JsonNode event : events) {

            String type = event.path("T").asText();

            switch (type) {
                case "success" -> {
                    String status = event.path("msg").asText();

                    if ("connected".equals(status)) {
                        webSocket.sendText(createAuthMessage(), true);
                    }

                    if ("authenticated".equals(status)) {
                        System.out.println("Authentication successful");

                        webSocket.sendText(
                                createSubscriptionMessage(), true);
                    }
                }

                case "subscription" ->
                    System.out.println("Subscribed: " + event);

                case "t" -> {

                    MarketEvent trade = tradeParser.parse(event, receivedTime);

                    staleFeedDetector.recordEvent(trade);

                    metrics.recordReceived();

                    if (queue.publish(trade)) {

                        metrics.recordPublished();

                    } else {

                        metrics.recordRejected();

                        System.err.println(
                                "Queue overflow: " + trade.tradeId());
                    }
                }

                case "error" -> {

                    markDisconnected();

                    System.err.println(
                            "Alpaca error: " + event);

                    webSocket.abort();
                }

                default ->
                    System.out.println("Other event: " + event);
            }
        }
    }

}