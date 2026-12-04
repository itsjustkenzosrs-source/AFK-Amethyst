package com.afkamethyst;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("afk-amethyst")
public interface AfkAmethystConfig extends Config
{
    @ConfigItem(
        keyName = "enhancedUtilities",
        name = "Enhanced Amethyst Utilities",
        description = "Show inventory space and session arrowtip and dart tip production counters"
    )
    default boolean enhancedUtilities()
    {
        return false;
    }
}
