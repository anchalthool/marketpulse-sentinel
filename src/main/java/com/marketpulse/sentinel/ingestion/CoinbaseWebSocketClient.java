package com.marketpulse.sentinel.ingestion;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;

public class CoinbaseWebSocketClient {

    private static final String URL =
        "wss://ws-feed.exchange.coinbase.com";

    private final HttpClient httpClient =
        HttpClient.newHttpClient();

    public WebSocket connect() {
        return httpClient
            .newWebSocketBuilder()
            .buildAsync(
                URI.create(URL),
                new WebSocket.Listener() {

                    @Override
                    public void onOpen(WebSocket webSocket) {
                        System.out.println("Connected to Coinbase");
                        webSocket.request(1);
                    }
                }
            )
            .join();
    }
}