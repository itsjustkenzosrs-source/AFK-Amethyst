package com.afkamethyst;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Calcified Rocks-style centered mining overlay with Amethyst session stats. */
public class AfkAmethystFullscreenOverlay extends Overlay
{
    private static final Color DARK_OVERLAY = new Color(17, 12, 22);
    private static final Color AMETHYST = new Color(190, 125, 245);
    private static final Color PALE_AMETHYST = new Color(226, 198, 255);
    private static final Color PALE_PURPLE = new Color(235, 220, 255);

    @Inject private Client client;
    @Inject private AfkAmethystPlugin plugin;

    @Inject
    private AfkAmethystFullscreenOverlay()
    {
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ALWAYS_ON_TOP);
        setPriority(PRIORITY_HIGHEST);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (plugin.isMouseOnGameCanvas() || !plugin.isActivelyMining() || !plugin.isPlayerNearTrackedRock())
        {
            return null;
        }

        int width = client.getCanvasWidth();
        int height = client.getCanvasHeight();
        if (width <= 0 || height <= 0)
        {
            return null;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int opacity = Math.max(10, Math.min(85, plugin.getConfig().overlayOpacity()));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity / 100.0f));
            g.setColor(DARK_OVERLAY);
            g.fillRect(0, 0, width, height);
            g.setComposite(AlphaComposite.SrcOver);

            int centerX = width / 2;
            int centerY = height / 2;
            AfkAmethystSession session = plugin.getSession();
            boolean utilities = plugin.getConfig().enhancedUtilities();

            g.setFont(new Font("Serif", Font.BOLD, 24));
            g.setColor(AMETHYST);
            drawCentered(g, "✦ AFK AMETHYST ✦", centerX, centerY - 88);

            g.setFont(new Font("SansSerif", Font.BOLD, 48));
            g.setColor(PALE_AMETHYST);
            drawCentered(g, plugin.getRockTracker().getCountdownText(), centerX, centerY - 30);

            g.setFont(new Font("SansSerif", Font.PLAIN, 15));
            g.setColor(AMETHYST);
            drawCentered(g, "Mining countdown", centerX, centerY + 1);

            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.setColor(PALE_AMETHYST);
            drawCentered(g, String.format("%,d amethyst mined", session.getAmethystMined()), centerX, centerY + 39);

            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.setColor(PALE_PURPLE);
            drawCentered(g, String.format("%,d mining XP gained", session.getMiningXpGained()), centerX, centerY + 73);

            if (utilities)
            {
                g.setFont(new Font("SansSerif", Font.BOLD, 17));
                drawCentered(g, String.format("%,d arrowtips  •  %,d dart tips",
                    session.getArrowTipsMade(), session.getDartTipsMade()), centerX, centerY + 108);
                drawCentered(g, String.format("%d inventory spaces",
                    session.getInventorySlotsRemaining()), centerX, centerY + 139);
            }
        }
        finally
        {
            g.dispose();
        }
        return new Dimension(width, height);
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY)
    {
        g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baselineY);
    }
}
