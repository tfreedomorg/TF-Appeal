package me.totalfreedom.tfappeal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Which forum topic each player's latest appeal is, kept in appeals.json so it survives proxy
 * restarts. Players are matched by UUID or by name, because on the mixed-mode proxy the same
 * person can join with either an online or an offline UUID.
 */
public final class AppealStore
{
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = TypeToken.getParameterized(List.class, StoredAppeal.class).getType();

    private final List<StoredAppeal> appeals;
    private final Path file;

    private AppealStore(final Path file, final List<StoredAppeal> loaded)
    {
        this.file = file;
        this.appeals = new ArrayList<>(loaded);
    }

    public static AppealStore load(final Path dataDirectory) throws IOException
    {
        final Path file = dataDirectory.resolve("appeals.json");
        if (Files.notExists(file))
            return new AppealStore(file, List.of());

        try (Reader reader = Files.newBufferedReader(file))
        {
            final List<StoredAppeal> loaded = GSON.fromJson(reader, LIST_TYPE);
            return new AppealStore(file, loaded == null ? List.of() : loaded);
        }
        catch (JsonParseException ex)
        {
            throw new IOException("appeals.json is corrupt", ex);
        }
    }

    public synchronized Optional<StoredAppeal> find(final UUID uuid, final String username)
    {
        return appeals.stream()
                      .filter(appeal -> isSamePlayer(appeal, uuid, username))
                      .max(Comparator.comparingLong(StoredAppeal::submittedAt));
    }

    /** Remembers a new appeal in place of the player's older ones, then writes the file. */
    public synchronized void record(final StoredAppeal appeal) throws IOException
    {
        appeals.removeIf(old -> isSamePlayer(old, appeal.uuid(), appeal.username()));
        appeals.add(appeal);
        save();
    }

    private void save() throws IOException
    {
        Files.createDirectories(file.getParent());
        final Path temporary = file.resolveSibling("appeals.json.tmp");
        Files.writeString(temporary, GSON.toJson(appeals, LIST_TYPE));
        // Swap the new file in with one move, so a crash mid-write can't leave a half-written appeals.json
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static boolean isSamePlayer(final StoredAppeal appeal, final UUID uuid, final String username)
    {
        return appeal.uuid().equals(uuid) || appeal.username().equalsIgnoreCase(username);
    }
}