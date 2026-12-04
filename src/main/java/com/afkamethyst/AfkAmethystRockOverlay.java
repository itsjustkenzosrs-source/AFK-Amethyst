package com.afkamethyst;

import java.awt.Color;
import java.awt.Dimension;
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
    private static final Color BACKGROUND = new Color(24, 16, 32, 220);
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
        if (!plugin.isMouseOnGameCanvas() || !plugin.isPlayerNearTrackedRock())
        {
            return null;
        }

        WallObject rock = plugin.getRockTracker().getCurrentRock();
        String remaining = plugin.getRockTracker().getRemainingText();
        if (rock == null || remaining.isEmpty())
        {
            return null;
        }

        String label = "Amethyst: " + remaining;
        Point point = rock.getCanvasTextLocation(graphics, label, 55);
        if (point == null)
        {
            return null;
        }

        int width = graphics.getFontMetrics().stringWidth(label);
        int x = point.getX() - width / 2 - 7;
        int y = point.getY() - 15;
        graphics.setColor(BACKGROUND);
        graphics.fillRoundRect(x, y, width + 14, 22, 8, 8);
        graphics.setColor(TEXT);
        graphics.drawString(label, point.getX() - width / 2, point.getY());
        return null;
    }
}
