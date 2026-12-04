package com.afkamethyst;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LayoutableRenderableEntity;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

public class AfkAmethystOverlay extends OverlayPanel
{
    private static final Color LABEL_COLOR = new Color(218, 205, 232);
    private static final Color VALUE_COLOR = new Color(224, 151, 226);
    private static final Color PANEL_COLOR = new Color(24, 16, 32, 220);

    @Inject
    private AfkAmethystPlugin plugin;

    @Inject
    private ItemManager itemManager;

    @Inject
    private AfkAmethystOverlay()
    {
        setPosition(OverlayPosition.TOP_LEFT);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (plugin.isMouseOnGameCanvas())
        {
            return null;
        }
        panelComponent.getChildren().clear();
        panelComponent.setBackgroundColor(new Color(24, 16, 32, plugin.getConfig().overlayOpacity()));
        AfkAmethystSession session = plugin.getSession();

        panelComponent.getChildren().add(TitleComponent.builder()
            .text("AFK Amethyst")
            .color(new Color(220, 166, 236))
            .build());

        panelComponent.getChildren().add(TitleComponent.builder()
            .text("Mining Countdown")
            .color(LABEL_COLOR)
            .build());

        panelComponent.getChildren().add(TitleComponent.builder()
            .text(plugin.getRockTracker().getCountdownText())
            .color(new Color(239, 145, 225))
            .build());

        panelComponent.getChildren().add(LineComponent.builder()\n            .left("Remaining Amethyst")\n            .right(plugin.getRockTracker().getRemainingText().isEmpty() ? "—" : plugin.getRockTracker().getRemainingText())\n            .leftColor(LABEL_COLOR)\n            .rightColor(VALUE_COLOR)\n            .build());\n\n        panelComponent.getChildren().add(new IconLine(
            itemManager.getImage(AfkAmethystSession.AMETHYST_ID),
            "Amethyst mined",
            Integer.toString(session.getAmethystMined())));

        panelComponent.getChildren().add(LineComponent.builder()
            .left("Mining XP gained")
            .right(Integer.toString(session.getMiningXpGained()))
            .leftColor(LABEL_COLOR)
            .rightColor(VALUE_COLOR)
            .build());

        panelComponent.getChildren().add(LineComponent.builder()
            .left("Mining XP / hour")
            .right(Integer.toString(session.getMiningXpPerHour()))
            .leftColor(LABEL_COLOR)
            .rightColor(VALUE_COLOR)
            .build());

        if (plugin.getConfig().enhancedUtilities())
        {
            panelComponent.getChildren().add(new IconLine(
                itemManager.getImage(AfkAmethystSession.AMETHYST_ARROW_TIPS_ID),
                "Arrowtips made",
                Integer.toString(session.getArrowTipsMade())));

            panelComponent.getChildren().add(new IconLine(
                itemManager.getImage(AfkAmethystSession.AMETHYST_DART_TIP_ID),
                "Dart tips made",
                Integer.toString(session.getDartTipsMade())));

            panelComponent.getChildren().add(LineComponent.builder()
                .left("Inventory spaces")
                .right(Integer.toString(session.getInventorySlotsRemaining()))
                .leftColor(LABEL_COLOR)
                .rightColor(VALUE_COLOR)
                .build());
        }

        return super.render(graphics);
    }

    private static final class IconLine implements LayoutableRenderableEntity
    {
        private final BufferedImage icon;
        private final String label;
        private final String value;
        private final Rectangle bounds = new Rectangle();
        private Point preferredLocation = new Point();
        private Dimension preferredSize = new Dimension(150, 22);

        private IconLine(BufferedImage icon, String label, String value)
        {
            this.icon = icon;
            this.label = label;
            this.value = value;
        }

        @Override
        public Dimension render(Graphics2D graphics)
        {
            int x = preferredLocation.x;
            int y = preferredLocation.y;
            int rowHeight = 22;

            if (icon != null)
            {
                graphics.drawImage(icon, x, y + 1, 20, 20, null);
            }

            FontMetrics metrics = graphics.getFontMetrics();
            graphics.setColor(LABEL_COLOR);
            graphics.drawString(label, x + 24, y + (rowHeight - metrics.getHeight()) / 2 + metrics.getAscent());

            graphics.setColor(VALUE_COLOR);
            graphics.drawString(value,
                x + preferredSize.width - metrics.stringWidth(value),
                y + (rowHeight - metrics.getHeight()) / 2 + metrics.getAscent());

            Dimension size = new Dimension(preferredSize.width, rowHeight);
            bounds.setLocation(preferredLocation);
            bounds.setSize(size);
            return size;
        }

        @Override
        public Rectangle getBounds()
        {
            return bounds;
        }

        @Override
        public void setPreferredLocation(Point position)
        {
            preferredLocation = position;
        }

        @Override
        public void setPreferredSize(Dimension dimension)
        {
            preferredSize = dimension;
        }
    }
}
