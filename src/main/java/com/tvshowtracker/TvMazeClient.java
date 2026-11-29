package com.tvshowtracker;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Talks to the TvMaze API and returns the raw JSON text.
 */
public class TvMazeClient {
    private static final String BASE_URL = "https://api.tvmaze.com";
    private final HttpClient http = HttpClient.newHttpClient();

    // Searches for the best match for a show name, including its next episode.
    // Returns the raw JSON, or Optional.empty() if no show matched.
    public Optional<String> fetchShowJson(String query) throws IOException, InterruptedException {
        String url = BASE_URL + "/singlesearch/shows?q="
            + URLEncoder.encode(query, StandardCharsets.UTF_8)
            + "&embed=nextepisode";
        
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 404) {
            return Optional.empty();
        }

        if (response.statusCode() != 200) {
            throw new IOException("TVMaze returned HTTP " + response.statusCode());
        }

        return Optional.of(response.body());
    }
}