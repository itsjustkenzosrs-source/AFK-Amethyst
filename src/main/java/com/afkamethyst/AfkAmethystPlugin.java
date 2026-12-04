package com.afkamethyst;

import com.google.inject.Provides;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.AnimationID;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WallObject;
import net.runelite.api.coords.Angle;
import net.runelite.api.coords.Direction;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetInfo;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(name = "AFK Amethyst")
public class AfkAmethystPlugin extends Plugin
{
    private static final int AMETHYST_WALL_ID = 11388;
    private static final int AMETHYST_WALL_ALT_ID = 11389;
    private static final int EXPERT_MINING_GLOVES_ID = 21392;
    private static final int CHISEL_ID = 1755;
    private static final int CHISEL_WARNING_RADIUS = 8;

    private static final Set<Integer> MINING_ANIMATIONS = new HashSet<>(Arrays.asList(
        AnimationID.MINING_MOTHERLODE_3A,
        AnimationID.MINING_MOTHERLODE_ADAMANT,
        AnimationID.MINING_MOTHERLODE_BLACK,
        AnimationID.MINING_MOTHERLODE_BRONZE,
        AnimationID.MINING_MOTHERLODE_CRYSTAL,
        AnimationID.MINING_MOTHERLODE_DRAGON,
        AnimationID.MINING_MOTHERLODE_DRAGON_OR,
        AnimationID.MINING_MOTHERLODE_DRAGON_OR_TRAILBLAZER,
        AnimationID.MINING_MOTHERLODE_DRAGON_UPGRADED,
        AnimationID.MINING_MOTHERLODE_GILDED,
        AnimationID.MINING_MOTHERLODE_INFERNAL,
        AnimationID.MINING_MOTHERLODE_IRON,
        AnimationID.MINING_MOTHERLODE_MITHRIL,
        AnimationID.MINING_MOTHERLODE_RUNE,
        AnimationID.MINING_MOTHERLODE_STEEL
    ));

    @Inject
    private Client client;

    @Inject
    private AfkAmethystConfig config;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private AfkAmethystOverlay overlay;

    @Inject
    private AfkAmethystChiselReminderOverlay chiselReminderOverlay;

    @Inject
    private AfkAmethystRockOverlay rockOverlay;

    private boolean chiselReminderVisible;

    private final AfkAmethystSession session = new AfkAmethystSession();
    private final AfkAmethystRockTracker rockTracker = new AfkAmethystRockTracker();

    @Override
    protected void startUp()
    {
        session.reset(client.getSkillExperience(Skill.MINING), client.getSkillExperience(Skill.CRAFTING));
        session.initializeInventory(client.getItemContainer(InventoryID.INV));
        rockTracker.clear();
        overlayManager.add(overlay);
        overlayManager.add(chiselReminderOverlay);
        overlayManager.add(rockOverlay);
        log.info("AFK Amethyst started");
    }

    @Override
    protected void shutDown()
    {
        overlayManager.remove(overlay);
        overlayManager.remove(chiselReminderOverlay);
        overlayManager.remove(rockOverlay);
        chiselReminderVisible = false;
        rockTracker.clear();
        log.info("AFK Amethyst stopped");
    }

    @Subscribe
    public void onStatChanged(StatChanged event)
    {
        session.onStatChanged(event);
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event)
    {
        session.onInventoryChanged(event);
    }

    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if ((event.getType() == ChatMessageType.GAMEMESSAGE || event.getType() == ChatMessageType.SPAM)
            && "You manage to mine some amethyst.".equals(event.getMessage()))
        {
            session.recordAmethystMineMessage();
            // Capture the facing wall before applying the successful-mine event;
            // chat and game-tick events can arrive in either order.
            rockTracker.onSuccessfulMine();
        }
    }

    @Subscribe
    public void onWallObjectDespawned(WallObjectDespawned event)
    {
        rockTracker.onRockDespawned(event.getWallObject());
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        session.onGameTick(event);
        updateTargetRock();
        Player player = client.getLocalPlayer();
        rockTracker.onGameTick(event, player != null && MINING_ANIMATIONS.contains(player.getAnimation()));
        updateChiselReminder();
    }

    private void updateTargetRock()
    {
        Player player = client.getLocalPlayer();
        if (player == null || !MINING_ANIMATIONS.contains(player.getAnimation()))
        {
            return;
        }

        WorldPoint playerLocation = player.getWorldLocation();
        if (playerLocation == null)
        {
            return;
        }

        Direction direction = new Angle(player.getOrientation()).getNearestDirection();
        WorldPoint facingPoint;
        switch (direction)
        {
            case NORTH:
                facingPoint = playerLocation.dy(1);
                break;
            case SOUTH:
                facingPoint = playerLocation.dy(-1);
                break;
            case EAST:
                facingPoint = playerLocation.dx(1);
                break;
            case WEST:
                facingPoint = playerLocation.dx(-1);
                break;
            default:
                return;
        }

        LocalPoint localPoint = LocalPoint.fromWorld(client, facingPoint);
        if (localPoint == null)
        {
            return;
        }

        Tile[][][] tiles = player.getWorldView().getScene().getTiles();
        int plane = facingPoint.getPlane();
        int sceneX = localPoint.getSceneX();
        int sceneY = localPoint.getSceneY();
        if (plane < 0 || plane >= tiles.length || sceneX < 0 || sceneX >= tiles[plane].length
            || sceneY < 0 || sceneY >= tiles[plane][sceneX].length)
        {
            return;
        }

        Tile facingTile = tiles[plane][sceneX][sceneY];
        WallObject wall = facingTile == null ? null : facingTile.getWallObject();
        if (wall != null && (wall.getId() == AMETHYST_WALL_ID || wall.getId() == AMETHYST_WALL_ALT_ID))
        {
            rockTracker.targetRock(wall, hasExpertMiningGloves());
        }
    }

    boolean isMouseOnGameCanvas()
    {
        net.runelite.api.Point mouse = client.getMouseCanvasPosition();
        if (mouse == null)
        {
            return false;
        }

        Widget[] viewports = {
            client.getWidget(WidgetInfo.FIXED_VIEWPORT),
            client.getWidget(WidgetInfo.RESIZABLE_VIEWPORT_OLD_SCHOOL_BOX),
            client.getWidget(WidgetInfo.RESIZABLE_VIEWPORT_BOTTOM_LINE)
        };

        for (Widget viewport : viewports)
        {
            if (viewport != null && viewport.getBounds() != null && viewport.getBounds().contains(mouse.getX(), mouse.getY()))
            {
                return true;
            }
        }
        return false;
    }

    private void updateChiselReminder()
    {
        chiselReminderVisible = false;
        if (!config.enhancedUtilities())
        {
            return;
        }

        ItemContainer inventory = client.getItemContainer(InventoryID.INV);
        if (inventory != null)
        {
            for (Item item : inventory.getItems())
            {
                if (item != null && item.getId() == CHISEL_ID && item.getQuantity() > 0)
                {
                    return;
                }
            }
        }

        Player player = client.getLocalPlayer();
        if (player == null || player.getLocalLocation() == null)
        {
            return;
        }

        Tile[][][] tiles = player.getWorldView().getScene().getTiles();
        int plane = player.getWorldLocation().getPlane();
        int centerX = player.getLocalLocation().getSceneX();
        int centerY = player.getLocalLocation().getSceneY();
        if (plane < 0 || plane >= tiles.length || tiles[plane] == null)
        {
            return;
        }

        for (int x = Math.max(0, centerX - CHISEL_WARNING_RADIUS);
             x <= Math.min(tiles[plane].length - 1, centerX + CHISEL_WARNING_RADIUS); x++)
        {
            if (tiles[plane][x] == null)
            {
                continue;
            }
            for (int y = Math.max(0, centerY - CHISEL_WARNING_RADIUS);
                 y <= Math.min(tiles[plane][x].length - 1, centerY + CHISEL_WARNING_RADIUS); y++)
            {
                Tile tile = tiles[plane][x][y];
                WallObject wall = tile == null ? null : tile.getWallObject();
                if (wall != null && (wall.getId() == AMETHYST_WALL_ID || wall.getId() == AMETHYST_WALL_ALT_ID))
                {
                    chiselReminderVisible = true;
                    return;
                }
            }
        }
    }

    boolean isChiselReminderVisible()
    {
        return chiselReminderVisible;
    }

    private boolean hasExpertMiningGloves()
    {
        ItemContainer equipment = client.getItemContainer(InventoryID.WORN);
        if (equipment == null)
        {
            return false;
        }

        Item gloves = equipment.getItem(EquipmentInventorySlot.GLOVES.getSlotIdx());
        return gloves != null && gloves.getId() == EXPERT_MINING_GLOVES_ID;
    }

    @Provides
    AfkAmethystConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(AfkAmethystConfig.class);
    }

    AfkAmethystConfig getConfig()
    {
        return config;
    }

    AfkAmethystSession getSession()
    {
        return session;
    }

    AfkAmethystRockTracker getRockTracker()
    {
        return rockTracker;
    }
}
