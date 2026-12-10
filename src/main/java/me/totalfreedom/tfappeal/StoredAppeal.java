package me.totalfreedom.tfappeal;

import java.util.UUID;

/** One submitted appeal, as kept in appeals.json. submittedAt is in Unix seconds. */
public record StoredAppeal(UUID uuid, String username, long topicId, long submittedAt) {}