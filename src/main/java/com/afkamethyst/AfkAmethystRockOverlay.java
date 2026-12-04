package com.afkamethyst;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import net.runelite.api.Point;
import javax.inject.Inject;
import net.runelite.api.WallObject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.OverlayPosition;

public class AfkAmethystRockOverlay extends Overlay
{
    private static final Color TEXT = new Color(239, 160, 235);

    @Inject
    private AfkAmethystPlugin plugin;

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
        if (!plugin.isPlayerNearTrackedRock())
        {
            return null;
        }

        WallObject rock = plugin.getRockTracker().getCurrentRock();
        String remaining = plugin.getRockTracker().getRemainingText();
        if (rock == null || remaining.isEmpty())
        {
            return null;
        }

        Point point = rock.getCanvasTextLocation(graphics, remaining, 55);
        if (point == null)
        {
            return null;
        }

        java.awt.Font originalFont = graphics.getFont();
        graphics.setFont(originalFont.deriveFont(Font.BOLD, 16f));
        graphics.setColor(new Color(20, 12, 28, 210));
        graphics.drawString(remaining, point.getX() - graphics.getFontMetrics().stringWidth(remaining) / 2 + 1,
            point.getY() + 1);
        graphics.setColor(TEXT);
        graphics.drawString(remaining, point.getX() - graphics.getFontMetrics().stringWidth(remaining) / 2,
            point.getY());
        graphics.setFont(originalFont);
        return null;
    }
}
