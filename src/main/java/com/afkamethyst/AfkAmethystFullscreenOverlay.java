package com.afkamethyst;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Large centered session display shown while the mouse is away from the game
 * viewport. The compact panel remains visible while the mouse is over it.
 */
public class AfkAmethystFullscreenOverlay extends Overlay
{
    private static final Color PANEL = new Color(24, 16, 32, 238);
    private static final Color BORDER = new Color(166, 104, 188, 220);
    private static final Color LABEL = new Color(218, 205, 232);
    private static final Color VALUE = new Color(239, 160, 235);
    private static final Color MUTED = new Color(180, 160, 190);

    @Inject
    private Client client;

    @Inject
    private ItemManager itemManager;

    @Inject
    private AfkAmethystPlugin plugin;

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
        if (plugin.isMouseOnGameCanvas() || !plugin.isNearAmethystRocks())
        {
            return null;
        }

        int canvasWidth = client.getCanvasWidth();
        int canvasHeight = client.getCanvasHeight();
        if (canvasWidth <= 0 || canvasHeight <= 0)
        {
            return null;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(10, 7, 16, 78));
            g.fillRect(0, 0, canvasWidth, canvasHeight);

            AfkAmethystSession session = plugin.getSession();
            boolean utilities = plugin.getConfig().enhancedUtilities();
            int panelWidth = 440;
            int rowHeight = 38;
            int rows = utilities ? 7 : 4;
            int panelHeight = 132 + rows * rowHeight;
            int x = (canvasWidth - panelWidth) / 2;
            int y = (canvasHeight - panelHeight) / 2;

            g.setColor(PANEL);
            g.fillRoundRect(x, y, panelWidth, panelHeight, 24, 24);
            g.setStroke(new BasicStroke(2f));
            g.setColor(BORDER);
            g.drawRoundRect(x, y, panelWidth, panelHeight, 24, 24);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 25));
            g.setColor(new Color(226, 178, 241));
            drawCentered(g, "AFK AMETHYST", canvasWidth / 2, y + 42);

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.setColor(MUTED);
            drawCentered(g, "Move your mouse over the game to return to the compact panel",
                canvasWidth / 2, y + 66);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 23));
            g.setColor(VALUE);
            drawCentered(g, plugin.getRockTracker().getCountdownText(), canvasWidth / 2, y + 101);

            int rowY = y + 132;
            String remaining = plugin.getRockTracker().getRemainingText();
            drawRow(g, x + 32, rowY, "Amethyst left on this rock", remaining.isEmpty() ? "—" : remaining, null);
            rowY += rowHeight;
            drawRow(g, x + 32, rowY, "Amethyst mined this session",
                Integer.toString(session.getAmethystMined()), itemManager.getImage(AfkAmethystSession.AMETHYST_ID));
            rowY += rowHeight;
            drawRow(g, x + 32, rowY, "Mining XP gained",
                Integer.toString(session.getMiningXpGained()), null);
            rowY += rowHeight;

            if (utilities)
            {
                drawRow(g, x + 32, rowY, "Arrowtips made",
                    Integer.toString(session.getArrowTipsMade()),
                    itemManager.getImage(AfkAmethystSession.AMETHYST_ARROW_TIPS_ID));
                rowY += rowHeight;
                drawRow(g, x + 32, rowY, "Dart tips made",
                    Integer.toString(session.getDartTipsMade()),
                    itemManager.getImage(AfkAmethystSession.AMETHYST_DART_TIP_ID));
                rowY += rowHeight;
                drawRow(g, x + 32, rowY, "Inventory spaces",
                    Integer.toString(session.getInventorySlotsRemaining()), null);
            }
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    private void drawRow(Graphics2D g, int x, int y, String label, String value, BufferedImage icon)
    {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        FontMetrics metrics = g.getFontMetrics();
        int textX = x;
        if (icon != null)
        {
            g.drawImage(icon, x, y - 18, 22, 22, null);
            textX += 30;
        }

        g.setColor(LABEL);
        g.drawString(label, textX, y);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        g.setColor(VALUE);
        g.drawString(value, x + 370 - g.getFontMetrics().stringWidth(value), y);
        g.setColor(new Color(120, 91, 137, 110));
        g.drawLine(x, y + 12, x + 370, y + 12);
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY)
    {
        g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baselineY);
    }
}
