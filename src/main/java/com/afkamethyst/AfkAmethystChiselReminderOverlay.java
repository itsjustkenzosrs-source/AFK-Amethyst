package com.afkamethyst;

import java.awt.Color;
import java.awt.Dimension;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.TitleComponent;

/**
 * A temporary contextual reminder shown only near amethyst rocks when
 * Enhanced Amethyst Utilities is enabled and the player has no chisel.
 */
public class AfkAmethystChiselReminderOverlay extends OverlayPanel
{
    private static final Color PANEL_COLOR = new Color(24, 16, 32, 225);
    private static final Color WARNING_COLOR = new Color(255, 190, 220);

    @Inject
    private AfkAmethystPlugin plugin;

    @Inject
    private AfkAmethystChiselReminderOverlay()
    {
        setPosition(OverlayPosition.TOP_CENTER);
        setPriority(PRIORITY_HIGH);
    }

    @Override
    public Dimension render(java.awt.Graphics2D graphics)
    {
        if (!plugin.isChiselReminderVisible())
        {
            return null;
        }

        panelComponent.getChildren().clear();
        panelComponent.setBackgroundColor(new Color(24, 16, 32, plugin.getConfig().overlayOpacity()));
        panelComponent.getChildren().add(TitleComponent.builder()
            .text("No chisel in inventory")
            .color(WARNING_COLOR)
            .build());

        return super.render(graphics);
    }
}
