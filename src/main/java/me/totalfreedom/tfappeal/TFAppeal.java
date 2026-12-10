package me.totalfreedom.tfappeal;

import com.google.inject.Inject;

import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.event.EventManager;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;

import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;

@Plugin(id = "tfappeal", name = "TFAppeal", version = "1.0.0", authors = {"shroomp"})
public final class TFAppeal
{
    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;

    @Inject
    public TFAppeal(final ProxyServer proxy, final Logger logger, @DataDirectory final Path dataDirectory)
    {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(final ProxyInitializeEvent event)
    {
        final AppealSettings settings;
        final AppealStore appealStore;
        try
        {
            settings = AppealSettings.load(dataDirectory);
            appealStore = AppealStore.load(dataDirectory);
        }
        catch (IOException ex)
        {
            logger.error("Could not load config.properties or appeals.json; TFAppeal is disabled", ex);
            return;
        }

        if (!settings.isForumConfigured())
            logger.warn("api_key, api_username, or category_id is missing from config.properties; appeals can't be posted until they're set");

        final BanTracker banTracker = new BanTracker(logger, settings);
        final Command_appeal command = new Command_appeal(logger, settings, banTracker, appealStore, new ForumClient(settings));

        final EventManager eventManager = proxy.getEventManager();
        eventManager.register(this, banTracker);
        eventManager.register(this, command);

        final CommandManager commandManager = proxy.getCommandManager();
        commandManager.register(commandManager.metaBuilder("appeal").plugin(this).build(), command);
    }
}