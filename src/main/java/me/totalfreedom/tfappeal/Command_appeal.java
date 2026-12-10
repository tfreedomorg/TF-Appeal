package me.totalfreedom.tfappeal;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.proxy.Player;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import org.slf4j.Logger;

/**
 * /appeal, step by step. With no appeal in progress any /appeal starts one (after checking the
 * player is banned, the ban is appealable, and they have no open appeal). During an appeal,
 * /appeal <text> answers the current question, and back, cancel, and submit control the form.
 */
public final class Command_appeal implements SimpleCommand
{
    private final Map<UUID, AppealSession> sessions = new ConcurrentHashMap<>();
    private final Logger logger;
    private final AppealSettings settings;
    private final BanTracker banTracker;
    private final AppealStore appealStore;
    private final ForumClient forumClient;

    public Command_appeal(final Logger logger, final AppealSettings settings, final BanTracker banTracker,
                          final AppealStore appealStore, final ForumClient forumClient)
    {
        this.logger = logger;
        this.settings = settings;
        this.banTracker = banTracker;
        this.appealStore = appealStore;
        this.forumClient = forumClient;
    }

    /**
     * Only players on the limbo server can use this. Anywhere else this returns false, and
     * Velocity passes the command on to the backend as if this plugin did not exist.
     */
    @Override
    public boolean hasPermission(final Invocation invocation)
    {
        return invocation.source() instanceof Player player
            && player.getCurrentServer()
                     .map(connection -> connection.getServerInfo().getName())
                     .filter(settings.limboServer()::equalsIgnoreCase)
                     .isPresent();
    }

    @Override
    public void execute(final Invocation invocation)
    {
        final Player player = (Player) invocation.source();
        final AppealSession session = sessions.get(player.getUniqueId());
        if (session == null)
        {
            start(player);
            return;
        }

        final String input = String.join(" ", invocation.arguments()).strip();
        switch (input.toLowerCase(Locale.ROOT))
        {
            case "" -> AppealPrompts.show(player, session);
            case "cancel" ->
            {
                sessions.remove(player.getUniqueId());
                player.sendMessage(Component.text("Appeal cancelled. Type /appeal to start again.", NamedTextColor.GRAY));
            }
            case "back" ->
            {
                if (!session.back())
                    player.sendMessage(Component.text("This is the first question.", NamedTextColor.GRAY));
                AppealPrompts.show(player, session);
            }
            case "submit" -> submit(player, session);
            default ->
            {
                if (!session.answer(input))
                    player.sendMessage(Component.text("That isn't one of the options. Click one, or type it after /appeal.", NamedTextColor.RED));
                AppealPrompts.show(player, session);
            }
        }
    }

    @Subscribe
    public void onDisconnect(final DisconnectEvent event)
    {
        sessions.remove(event.getPlayer().getUniqueId());
    }

    private void start(final Player player)
    {
        final UUID uuid = player.getUniqueId();
        final BanRecord ban = banTracker.ban(uuid).orElse(null);
        if (ban == null)
        {
            player.sendMessage(banTracker.isChecked(uuid)
                ? Component.text("You're not banned, so there's nothing to appeal.", NamedTextColor.GREEN)
                : Component.text("Your ban can't be checked right now, probably because the server is restarting. "
                    + "Try again once it's back up.", NamedTextColor.RED));
            return;
        }

        if (!ban.isAppealable())
        {
            player.sendMessage(Component.text("Username bans can't be appealed. Change your Minecraft username to play again.",
                NamedTextColor.RED));
            return;
        }

        if (ban.expires().filter(expires -> expires.isBefore(Instant.now().plus(settings.minimumWait()))).isPresent())
        {
            player.sendMessage(Component.text(String.format("Your ban runs out within %d minutes, so there's no need to appeal. Just wait it out.",
                settings.minimumWait().toMinutes()), NamedTextColor.YELLOW));
            return;
        }

        appealStore.find(uuid, player.getUsername())
                   .ifPresentOrElse(
                        previous -> beginUnlessOpen(player, ban, previous),
                        () -> begin(player, ban));
    }

    /** Starts the form only once the forum confirms the player's previous appeal has been closed. */
    private void beginUnlessOpen(final Player player, final BanRecord ban, final StoredAppeal previous)
    {
        forumClient.isTopicOpen(previous.topicId())
                   .whenComplete((open, error) ->
                   {
                        if (error != null)
                        {
                            logger.warn("Could not check appeal topic {}", previous.topicId(), error);
                            player.sendMessage(Component.text("The forum can't be reached right now. Try again in a few minutes.",
                                NamedTextColor.RED));
                            return;
                        }

                        if (open)
                        {
                            final String url = settings.forumUrl().resolve(String.format("/t/%d", previous.topicId())).toString();
                            player.sendMessage(Component.text("You already have an open appeal. Staff will close it once they've decided: ",
                                    NamedTextColor.YELLOW)
                                .append(Component.text(url, NamedTextColor.AQUA)
                                                 .clickEvent(ClickEvent.openUrl(url))));
                            return;
                        }

                        begin(player, ban);
                   });
    }

    private void begin(final Player player, final BanRecord ban)
    {
        final AppealSession session = new AppealSession(AppealTemplate.forBan(ban), ban);
        // putIfAbsent, so two /appeals racing through the forum check can't start two forms
        if (sessions.putIfAbsent(player.getUniqueId(), session) == null)
            AppealPrompts.showStart(player, session, settings.forumUrl().resolve(session.template().guidePath()).toString());
    }

    private void submit(final Player player, final AppealSession session)
    {
        if (session.currentQuestion().isPresent())
        {
            player.sendMessage(Component.text("Answer every question first.", NamedTextColor.RED));
            AppealPrompts.show(player, session);
            return;
        }

        // Posting to the forum will come later
        player.sendMessage(Component.text("Submitting isn't hooked up yet!", NamedTextColor.GRAY));
    }
}