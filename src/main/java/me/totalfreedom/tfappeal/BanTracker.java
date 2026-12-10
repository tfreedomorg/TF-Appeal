package me.totalfreedom.tfappeal;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.KickedFromServerEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import org.slf4j.Logger;

/**
 * Remembers, per connected player, whether the main server's last word on them was a ban.
 * A player is in one of three states: banned (in {@code bans}), checked and not banned (only in
 * {@code checked}), or unknown (in neither), meaning the main server never answered, e.g.
 * because it is restarting.
 */
public final class BanTracker
{
    private final Map<UUID, BanRecord> bans = new ConcurrentHashMap<>();
    private final Set<UUID> checked = ConcurrentHashMap.newKeySet();
    private final Logger logger;
    private final AppealSettings settings;

    public BanTracker(final Logger logger, final AppealSettings settings)
    {
        this.logger = logger;
        this.settings = settings;
    }

    public Optional<BanRecord> ban(final UUID uuid)
    {
        return Optional.ofNullable(bans.get(uuid));
    }

    public boolean isChecked(final UUID uuid)
    {
        return checked.contains(uuid);
    }

    @Subscribe
    public void onKickedFromServer(final KickedFromServerEvent event)
    {
        if (!isServer(event.getServer(), settings.mainServer()))
            return;

        final UUID uuid = event.getPlayer().getUniqueId();
        // No reason means the connection itself failed (main server down), so the status stays unknown
        event.getServerKickReason().ifPresent(reason ->
        {
            checked.add(uuid);
            readBan(reason).ifPresentOrElse(record ->
            {
                bans.put(uuid, record);
                // Velocity would also print "You were kicked from main: <reason>". We show the
                // message ourselves on arrival in limbo, so keep the redirect but silence that line.
                if (event.getResult() instanceof KickedFromServerEvent.RedirectPlayer redirect)
                    event.setResult(KickedFromServerEvent.RedirectPlayer.create(redirect.getServer(), Component.empty()));
            },
            () -> bans.remove(uuid));
        });
    }

    @Subscribe
    public void onServerPostConnect(final ServerPostConnectEvent event)
    {
        final Player player = event.getPlayer();
        final UUID uuid = player.getUniqueId();
        final Optional<RegisteredServer> server = player.getCurrentServer()
                                                        .map(ServerConnection::getServer);

        if (server.filter(current -> isServer(current, settings.mainServer())).isPresent())
        {
            // They got onto the main server, so any ban we remembered has been lifted
            bans.remove(uuid);
            checked.add(uuid);
            return;
        }

        if (server.filter(current -> isServer(current, settings.limboServer())).isPresent())
            ban(uuid).ifPresent(record -> showBan(player, record));
    }

    @Subscribe
    public void onDisconnect(final DisconnectEvent event)
    {
        final UUID uuid = event.getPlayer().getUniqueId();
        bans.remove(uuid);
        checked.remove(uuid);
    }

    private Optional<BanRecord> readBan(final Component reason)
    {
        try
        {
            return BanRecord.fromKickMessage(reason);
        }
        catch (RuntimeException ex)
        {
            logger.warn("Could not read TFM's ban summary from a kick message", ex);
            return Optional.empty();
        }
    }

    private void showBan(final Player player, final BanRecord record)
    {
        player.sendMessage(record.kickMessage());
        if (record.isAppealable())
            player.sendMessage(Component.text("Type /appeal to appeal this ban.", NamedTextColor.YELLOW)
                                        .clickEvent(ClickEvent.runCommand("/appeal")));
    }

    private static boolean isServer(final RegisteredServer server, final String name)
    {
        return server.getServerInfo().getName().equalsIgnoreCase(name);
    }
}