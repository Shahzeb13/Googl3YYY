package com.searchengine;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public class Fetcher {
    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public static String fetchPages(String url) {
        return fetchPages(url, 2);
    }

    public static String fetchPages(String url, int retries) {
        for (int attempt = 1; attempt <= retries + 1; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(10))
                        .header("User-Agent", "MrImperfectCrawler/1.0")
                        .header("Accept", "text/html")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 429) {
                    String retryAfter = response.headers().firstValue("Retry-After").orElse("5");
                    int waitMs = Integer.parseInt(retryAfter) * 1000;
                    System.out.println("429 Too Many Requests. Waiting " + waitMs / 1000 + "s before retry...");
                    Thread.sleep(waitMs);
                    continue;
                }

                if (response.statusCode() >= 400 && response.statusCode() < 500) {
                    System.out.println("Client error " + response.statusCode() + ". Skipping.");
                    return null;
                }

                return response.body();

            } catch (Exception e) {
                System.out.println("Attempt " + attempt + " failed (network/timeout): " + e.getMessage());
                if (attempt <= retries) {
                    System.out.println("Retrying...");
                } else {
                    System.out.println("Max retries reached. Skipping.");
                    return null;
                }
            }
        }
        return null;
    }
}
