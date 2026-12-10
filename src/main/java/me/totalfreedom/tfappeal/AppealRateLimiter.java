package me.totalfreedom.tfappeal;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Caps how many appeals the whole proxy posts per hour, so a wave of bot accounts can't flood
 * the forum. It counts every player together on purpose: bots can use any name, UUID, or IP, so
 * per-player limits alone don't stop them.
 */
public final class AppealRateLimiter
{
    private final List<Instant> recent = new ArrayList<>();
    private final int maxPerHour;

    public AppealRateLimiter(final int maxPerHour)
    {
        this.maxPerHour = maxPerHour;
    }

    /** Takes a slot for an appeal posted at this time. False if this hour's slots are used up. */
    public synchronized boolean tryAcquire(final Instant now)
    {
        final Instant cutoff = now.minus(Duration.ofHours(1));
        recent.removeIf(postedAt -> postedAt.isBefore(cutoff));
        if (recent.size() >= maxPerHour)
            return false;

        recent.add(now);
        return true;
    }

    /** Hands a slot back when posting fails, so a forum outage doesn't use up the hour's allowance. */
    public synchronized void release(final Instant postedAt)
    {
        recent.remove(postedAt);
    }
}