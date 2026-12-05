package com.afkamethyst;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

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

    @Range(min = 10, max = 85)
    @ConfigItem(
        keyName = "overlayOpacity",
        name = "Overlay opacity",
        description = "Adjust the dark tint behind the centered mining overlay"
    )
    default int overlayOpacity()
    {
        return 35;
    }
}
