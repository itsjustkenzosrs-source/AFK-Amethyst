package com.afkamethyst;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Point;
import net.runelite.api.WallObject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

public class AfkAmethystRockOverlay extends Overlay
{
    private static final Color TEXT = new Color(218, 174, 255);
    private static final Font TIMER_FONT = new Font("SansSerif", Font.BOLD, 19);

    @Inject private AfkAmethystPlugin plugin;

    @Inject
    private AfkAmethystRockOverlay()
    {
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPriority(OverlayPriority.HIGH);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!plugin.isActivelyMining() || !plugin.isPlayerNearTrackedRock())
        {
            return null;
        }

        WallObject rock = plugin.getRockTracker().getCurrentRock();
        String remaining = plugin.getRockTracker().getRemainingText();
        if (rock == null || remaining.isEmpty())
        {
            return null;
        }

        Point point = rock.getCanvasTextLocation(graphics, remaining, 65);
        if (point == null)
        {
            return null;
        }

        Font originalFont = graphics.getFont();
        try
        {
            graphics.setFont(TIMER_FONT);
            OverlayUtil.renderTextLocation(graphics, point, remaining, TEXT);
        }
        finally
        {
            graphics.setFont(originalFont);
        }
        return null;
    }
}
