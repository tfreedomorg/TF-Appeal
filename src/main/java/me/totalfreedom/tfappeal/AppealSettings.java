package me.totalfreedom.tfappeal;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Properties;

public record AppealSettings(String mainServer, String limboServer, URI forumUrl, Duration minimumWait,
                             String apiKey, String apiUsername, int categoryId, int maxAppealsPerHour)
{
    public static AppealSettings load(final Path dataDirectory) throws IOException
    {
        final Path file = dataDirectory.resolve("config.properties");
        if (Files.notExists(file))
        {
            Files.createDirectories(dataDirectory);
            try (InputStream defaults = AppealSettings.class.getResourceAsStream("/config.properties"))
            {
                Files.copy(Objects.requireNonNull(defaults), file);
            }
        }

        final Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file))
        {
            properties.load(reader);
        }

        return new AppealSettings(
            properties.getProperty("main_server", "main").strip(),
            properties.getProperty("limbo_server", "limbo").strip(),
            URI.create(properties.getProperty("forum_url", "https://forum.tfreedom.org").strip()),
            Duration.ofMinutes(Long.parseLong(properties.getProperty("min_wait_minutes", "10").strip())),
            properties.getProperty("api_key", "").strip(),
            properties.getProperty("api_username", "").strip(),
            Integer.parseInt(properties.getProperty("category_id", "0").strip()),
            Integer.parseInt(properties.getProperty("max_appeals_per_hour", "5").strip()));
    }

    public boolean isForumConfigured()
    {
        return !apiKey.isEmpty() && !apiUsername.isEmpty() && categoryId > 0;
    }

    /**
     * Leaves the API key out. A record's default toString prints every field, so logging these
     * settings anywhere would otherwise write the key into the proxy log.
     */
    @Override
    public String toString()
    {
        return String.format("AppealSettings[mainServer=%s, limboServer=%s, forumUrl=%s, minimumWait=%s, apiUsername=%s, categoryId=%d, maxAppealsPerHour=%d]",
            mainServer, limboServer, forumUrl, minimumWait, apiUsername, categoryId, maxAppealsPerHour);
    }
}