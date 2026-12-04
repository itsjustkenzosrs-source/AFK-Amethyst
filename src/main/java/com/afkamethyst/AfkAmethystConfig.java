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
    @Range(min = 80, max = 255)
    @ConfigItem(
        keyName = "overlayOpacity",
        name = "Overlay opacity",
        description = "Adjust the transparency of the AFK Amethyst panels"
    )
    default int overlayOpacity()
    {
        return 220;
    }

}
