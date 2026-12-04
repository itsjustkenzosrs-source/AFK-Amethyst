package com.afkamethyst;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
    name = "AFK Amethyst"
)
public class AfkAmethystPlugin extends Plugin
{
    @Inject
    private AfkAmethystConfig config;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private AfkAmethystOverlay overlay;

    @Override
    protected void startUp()
    {
        overlayManager.add(overlay);
        log.info("AFK Amethyst started");
    }

    @Override
    protected void shutDown()
    {
        overlayManager.remove(overlay);
        log.info("AFK Amethyst stopped");
    }

    @Provides
    AfkAmethystConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(AfkAmethystConfig.class);
    }

    AfkAmethystConfig getConfig()
    {
        return config;
    }
}
