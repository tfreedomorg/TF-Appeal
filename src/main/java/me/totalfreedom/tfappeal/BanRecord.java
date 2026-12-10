package me.totalfreedom.tfappeal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.time.Instant;
import java.util.Optional;

import net.kyori.adventure.text.Component;

/**
 * A ban as TFM described it in the hidden summary on its kick message (see TFM's
 * Ban.KICK_MARKER_PREFIX). The type is "temp", "ip", or "perm" for appealable bans, or "name"
 * for /banname. The reason is raw TFM text and may still contain &-color codes.
 */
public record BanRecord(String type, Optional<String> reason, Optional<String> bannedBy,
                        Optional<Instant> expires, Component kickMessage)
{
    private static final String MARKER_PREFIX = "tfm-ban:";

    /**
     * Reads the summary TFM puts in the root component's insertion field. Empty when the kick
     * was not a ban. Throws if the summary is there but malformed.
     */
    public static Optional<BanRecord> fromKickMessage(final Component kickMessage)
    {
        final String insertion = kickMessage.insertion();
        if (insertion == null || !insertion.startsWith(MARKER_PREFIX))
            return Optional.empty();

        final JsonObject marker = JsonParser.parseString(insertion.substring(MARKER_PREFIX.length()))
                                            .getAsJsonObject();

        return Optional.of(new BanRecord(
            marker.get("type").getAsString(),
            optionalString(marker, "reason"),
            optionalString(marker, "by"),
            optionalElement(marker, "expires").map(JsonElement::getAsLong)
                                              .map(Instant::ofEpochSecond),
            // In chat the insertion would make shift-click paste the summary, so drop it
            kickMessage.insertion(null)));
    }

    public boolean isAppealable()
    {
        return !type.equals("name");
    }

    /** /banip and permbans both use the permban release form. */
    public boolean usesPermbanForm()
    {
        return type.equals("ip") || type.equals("perm");
    }

    private static Optional<String> optionalString(final JsonObject marker, final String key)
    {
        return optionalElement(marker, key).map(JsonElement::getAsString);
    }

    private static Optional<JsonElement> optionalElement(final JsonObject marker, final String key)
    {
        return Optional.ofNullable(marker.get(key))
                       .filter(element -> !element.isJsonNull());
    }
}