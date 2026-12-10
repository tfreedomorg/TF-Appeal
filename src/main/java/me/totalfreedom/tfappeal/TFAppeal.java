package me.totalfreedom.tfappeal;

import com.google.inject.Inject;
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
        try
        {
            settings = AppealSettings.load(dataDirectory);
        }
        catch (IOException ex)
        {
            logger.error("Could not load config.properties; TFAppeal is disabled", ex);
            return;
        }

        proxy.getEventManager().register(this, new BanTracker(logger, settings));
    }
}