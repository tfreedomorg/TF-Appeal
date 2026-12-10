package me.totalfreedom.tfappeal;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class ForumClient
{
    private final HttpClient httpClient = HttpClient.newBuilder()
                                                    .connectTimeout(Duration.ofSeconds(10))
                                                    .followRedirects(HttpClient.Redirect.NORMAL)
                                                    .build();
    private final AppealSettings settings;

    public ForumClient(final AppealSettings settings)
    {
        this.settings = settings;
    }

    /**
     * Whether staff still have the topic open. The appeals category is public, so this needs no
     * API key. Completed exceptionally when the forum can't be reached or answers oddly.
     */
    public CompletableFuture<Boolean> isTopicOpen(final long topicId)
    {
        final HttpRequest request = HttpRequest.newBuilder(settings.forumUrl().resolve(String.format("/t/%d.json", topicId)))
                                               .timeout(Duration.ofSeconds(10))
                                               .header("Accept", "application/json")
                                               .GET()
                                               .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                         .thenApply(ForumClient::isOpen);
    }

    private static boolean isOpen(final HttpResponse<String> response)
    {
        // A deleted topic is 404 for anonymous readers; count that as closed
        if (response.statusCode() == 404)
            return false;
        if (response.statusCode() != 200)
            throw new IllegalStateException(String.format("Forum returned %d for a topic lookup", response.statusCode()));

        final JsonObject topic = JsonParser.parseString(response.body()).getAsJsonObject();
        return !topic.get("closed").getAsBoolean() && !topic.get("archived").getAsBoolean();
    }
}