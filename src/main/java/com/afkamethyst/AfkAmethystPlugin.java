package com.afkamethyst;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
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
    private Client client;

    @Inject
    private AfkAmethystConfig config;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private AfkAmethystOverlay overlay;

    private final AfkAmethystSession session = new AfkAmethystSession();

    @Override
    protected void startUp()
    {
        session.reset(client.getSkillExperience(Skill.MINING), client.getSkillExperience(Skill.CRAFTING));
        session.initializeInventory(client.getItemContainer(InventoryID.INV));
        overlayManager.add(overlay);
        log.info("AFK Amethyst started");
    }

    @Override
    protected void shutDown()
    {
        overlayManager.remove(overlay);
        log.info("AFK Amethyst stopped");
    }

    @Subscribe
    public void onStatChanged(StatChanged event)
    {
        session.onStatChanged(event);
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event)
    {
        session.onInventoryChanged(event);
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        session.onGameTick(event);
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

    AfkAmethystSession getSession()
    {
        return session;
    }
}
