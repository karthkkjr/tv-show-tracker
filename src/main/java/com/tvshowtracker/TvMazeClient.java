package com.tvshowtracker;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Talks to the TVMaze API and returns the raw JSON text.
 * Uses timeouts, and retries briefly if TVMaze says sending requests too fast (HTTP 429).
 */
public class TvMazeClient {
    private static final String BASE_URL = "https://api.tvmaze.com";
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build();

    // Searches for the best match for a show name, including its next episode.
    // Returns the raw JSON, or Optional.empty() if no show matched.
    public Optional<String> fetchShowJson(String query) throws IOException, InterruptedException {
        String url = BASE_URL + "/singlesearch/shows?q="
                + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&embed=nextepisode";
        return get(url);
    }

    // Looks up a show by its TVMaze ID, including its next episode.
    // Returns the raw JSON, or Optional.empty() if the ID doesn't exist.

    public Optional<String> fetchShowByIdJson(int showId) throws IOException, InterruptedException {
        String url = BASE_URL + "/shows/" + showId + "?embed=nextepisode";
        return get(url);
    }

    private Optional<String> get(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .GET()
                .build();

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();

            if (status == 200) {
                return Optional.of(response.body());
            }
            if (status == 404) {
                return Optional.empty();
            }
            if (status == 429 && attempt < MAX_ATTEMPTS) {
                Thread.sleep(1000L * attempt);   // wait 1s, then 2s, then try again
                continue;
            }
            if (status == 429) {
                throw new IOException("TVMaze is limiting requests right now. Wait a few seconds and try again.");
            }
            throw new IOException("TVMaze returned HTTP " + status);
        }
        throw new IOException("TVMaze request failed");
    }
}