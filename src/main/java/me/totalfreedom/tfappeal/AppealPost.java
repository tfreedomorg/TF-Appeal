package me.totalfreedom.tfappeal;

import com.velocitypowered.api.proxy.Player;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Builds the forum topic for a finished appeal: the forum template's numbered questions with the
 * answers filled in, as plain text, followed by the ban details TFM reported.
 */
public final class AppealPost
{
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
                                                                        .withZone(ZoneOffset.UTC);

    /** Forum code block don't wrap, so lines longer than this would scroll sideways. */
    private static final int WRAP_WIDTH = 80;

    private AppealPost() {}

    public static String title(final Player player, final AppealSession session, final Instant submittedAt)
    {
        // The time keeps titles unique; Discourse rejects a title that's already in use
        return String.format("%s: %s (%s)", session.template().name(), player.getUsername(), TIMESTAMP.format(submittedAt));
    }

    public static String body(final Player player, final AppealSession session)
    {
        final List<AppealPostItem> items = session.template().postItems();
        final BanRecord ban = session.ban();
        final StringBuilder text = new StringBuilder();

        text.append("Posted by AppealBot from the limbo server on behalf of this player. "
            + "To reply to staff, the player needs to log in to the forum and reply here.\n\n");

        IntStream.range(0, items.size())
                 .forEach(index -> text.append(String.format("%d. %s\n%s\n\n",
                    index +1,
                    items.get(index).question(),
                    items.get(index).answer().apply(player, session))));

        text.append("Ban details from the server\n");
        text.append(String.format("UUID: %s\n", player.getUniqueId()));
        text.append(String.format("Type: %s\n", describeType(ban)));
        ban.bannedBy()
           .ifPresent(by -> text.append(String.format("Banned by: %s\n", by)));
        ban.reason()
           .map(AppealPost::stripColorCodes)
           .ifPresent(reason -> text.append(String.format("Reason: %s\n", reason)));
        ban.expires()
           .ifPresent(expires -> text.append(String.format("Expires: %s\n", TIMESTAMP.format(expires))));

        // One plain-text code block around the whole post: Discourse renders nothing inside it, so player
        // text can't ping staff (@name), embed links or images, or use markdown. A backtick could close
        // the block early, so backticks become apostrophes.
        return String.format("```text\n%s\n```", wrap(text.toString().replace('`', '\'')));
    }

    private static String describeType(final BanRecord ban)
    {
        return switch (ban.type())
        {
            case "temp" -> "Temporary ban";
            case "ip" -> "IP ban with no expiry (/banip)";
            case "perm" -> "Permanent ban (permban list)";
            default -> ban.type();
        };
    }

    /** TFM ban reasons use &-color codes; they'd just be noise on the forum. */
    private static String stripColorCodes(final String text)
    {
        return text.replaceAll("&[0-9a-fk-orA-FK-OR]", "");
    }

    private static String wrap(final String text)
    {
        return text.lines()
                   .map(AppealPost::wrapLine)
                   .collect(Collectors.joining("\n"));
    }

    /**
     * Breaks one line at spaces so no piece is longer than WRAP_WIDTH. A single word longer than
     * that (e.g. a long URL) is left whole. A for loop because each word depends on the running
     * line length, which a stream can't carry cleanly.
     */
    private static String wrapLine(final String line)
    {
        final StringBuilder wrapped = new StringBuilder();
        int lineLength = 0;
        for (final String word : line.split(" "))
        {
            if (lineLength > 0 && lineLength + 1 + word.length() > WRAP_WIDTH)
            {
                wrapped.append('\n');
                lineLength = 0;
            }
            else if (lineLength > 0)
            {
                wrapped.append(' ');
                lineLength++;
            }

            wrapped.append(word);
            lineLength += word.length();
        }
        return wrapped.toString();
    }
}