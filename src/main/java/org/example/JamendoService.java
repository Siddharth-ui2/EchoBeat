
package org.example;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import io.github.cdimascio.dotenv.Dotenv;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class JamendoService {
    private static final Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing()
            .load();

    // Keep the same Client ID from your existing file.
    private static final String CLIENT_ID =  dotenv.get("JAMENDO_CLIENT_ID");

    private static final String API_URL =
            "https://api.jamendo.com/v3.0/tracks/";

    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 5;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    // Builds an unfiltered Jamendo API URL.
    private String buildUrl(String query, int offset) {

        if (CLIENT_ID == null || CLIENT_ID.isBlank()) {
            throw new IllegalStateException(
                    "Jamendo Client ID is missing. Check your .env file."
            );
        }

        String encodedQuery = URLEncoder.encode(
                query == null ? "" : query.trim(),
                StandardCharsets.UTF_8
        );

        return API_URL
                + "?client_id=" + CLIENT_ID
                + "&format=json"
                + "&limit=" + PAGE_SIZE
                + "&offset=" + offset
                + "&search=" + encodedQuery;
    }
    // Sends an HTTP request and parses the JSON response.
    private CompletableFuture<JsonObject> sendRequest(String url) {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();

        return httpClient.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString()
        ).thenApply(response -> {

            if (response.statusCode() != 200) {
                throw new RuntimeException(
                        "Jamendo API error: HTTP " + response.statusCode()
                );
            }

            JsonObject json = JsonParser.parseString(response.body())
                    .getAsJsonObject();

            JsonObject headers = json.getAsJsonObject("headers");

            if (headers != null
                    && headers.has("status")
                    && !"success".equalsIgnoreCase(
                    headers.get("status").getAsString())) {

                throw new RuntimeException(
                        "Jamendo API error: "
                                + headers.get("error_message").getAsString()
                );
            }

            return json;
        });
    }

    // Fetches one page of tracks.
    private CompletableFuture<JsonObject> fetchPage(
            String query, int offset) {
        return sendRequest(buildUrl(query, offset));
    }

    public CompletableFuture<JsonObject> searchTracks(String query) {
        return fetchPage(query, 0);
    }

    // Kept for compatibility and individual API testing.
    // This fetches the first page without applying API-side search filters.

    // Safely extracts a string from a JSON object.
    private String getString(JsonObject object, String key) {

        JsonElement element = object.get(key);

        if (element == null || element.isJsonNull()) {
            return "";
        }

        return element.getAsString();
    }

    // Converts one JSON track into an OnlineTrack object.
    private OnlineTrack convertTrack(JsonObject track) {

        String id = getString(track, "id");
        String name = getString(track, "name");
        String artist = getString(track, "artist_name");
        String audio = getString(track, "audio");
        String artwork = getString(track, "image");

        if (audio.isBlank()) {
            return null;
        }

        return new OnlineTrack(
                id,
                name,
                artist,
                audio,
                artwork
        );
    }

    // Fetches multiple pages using Jamendo's pagination URL.
    private CompletableFuture<List<OnlineTrack>> fetchAllPages(
            String url,
            List<OnlineTrack> collectedTracks,
            int pagesRemaining) {

        return sendRequest(url).thenCompose(response -> {

            JsonArray results = response.getAsJsonArray("results");

            if (results != null) {

                for (JsonElement element : results) {

                    if (!element.isJsonObject()) {
                        continue;
                    }

                    OnlineTrack track = convertTrack(
                            element.getAsJsonObject()
                    );

                    if (track != null) {
                        collectedTracks.add(track);
                    }
                }
            }

            System.out.println(
                    "Fetched tracks: " + collectedTracks.size()
            );

            // Stop if we have reached the page limit.
            if (pagesRemaining <= 1
                    || results == null
                    || results.size() == 0) {

                return CompletableFuture.completedFuture(
                        collectedTracks
                );
            }

            // Get the next page URL supplied by Jamendo.
            JsonObject headers = response.getAsJsonObject("headers");

            if (headers == null
                    || !headers.has("next")
                    || headers.get("next").isJsonNull()) {

                return CompletableFuture.completedFuture(
                        collectedTracks
                );
            }

            String nextUrl = headers.get("next").getAsString();

            return fetchAllPages(
                    nextUrl,
                    collectedTracks,
                    pagesRemaining - 1
            );
        });
    }

    // Fetches tracks and searches locally by name or artist.
    public CompletableFuture<List<OnlineTrack>> searchOnlineTracks(
            String query) {

        if (query == null || query.isBlank()) {
            return CompletableFuture.completedFuture(new ArrayList<>());
        }

        List<OnlineTrack> allTracks = new ArrayList<>();

        return fetchAllPages(
                buildUrl(query, 0),
                allTracks,
                MAX_PAGES
        ).thenApply(tracks -> {
            System.out.println(
                    "Jamendo search results: " + tracks.size()
            );
            return tracks;
        });
    }

    // Temporary test method.
    public static void main(String[] args) {

        JamendoService service = new JamendoService();

        service.searchOnlineTracks("TriFace")
                .thenAccept(tracks -> {

                    System.out.println("\nSEARCH RESULTS:");

                    for (OnlineTrack track : tracks) {

                        System.out.println(
                                track.getName()
                                        + " - "
                                        + track.getArtist()
                        );

                        System.out.println(
                                "Audio: " + track.getAudioUrl()
                        );
                    }

                    System.out.println(
                            "\nTotal matching tracks: " + tracks.size()
                    );
                })
                .exceptionally(error -> {

                    error.printStackTrace();
                    return null;

                })
                .join();
    }
}
