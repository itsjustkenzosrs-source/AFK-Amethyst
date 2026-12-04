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
import net.runelite.api.ItemComposition;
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
        rockTracker.onGameTick(event);
        updateTargetRock();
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
            rockTracker.targetRock(wall, hasExpertMiningGloves(), getPickaxeTicks(), client.getBoostedSkillLevel(Skill.MINING));
        }
    }

    private double getPickaxeTicks()
    {
        ItemContainer worn = client.getItemContainer(InventoryID.WORN);
        if (worn != null)
        {
            Item weapon = worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
            double ticks = getPickaxeTicks(weapon);
            if (ticks > 0)
            {
                return ticks;
            }
        }

        ItemContainer inventory = client.getItemContainer(InventoryID.INV);
        if (inventory != null)
        {
            for (Item item : inventory.getItems())
            {
                double ticks = getPickaxeTicks(item);
                if (ticks > 0)
                {
                    return ticks;
                }
            }
        }
        return 3.0;
    }

    private double getPickaxeTicks(Item item)
    {
        if (item == null || item.getId() <= 0)
        {
            return -1;
        }
        ItemComposition composition = client.getItemDefinition(item.getId());
        if (composition == null)
        {
            return -1;
        }
        String name = composition.getName().toLowerCase();
        if (!name.contains("pickaxe"))
        {
            return -1;
        }
        if (name.contains("crystal"))
        {
            return 2.75;
        }
        if (name.contains("dragon") || name.contains("infernal") || name.contains("3rd age"))
        {
            return 2.8333333333;
        }
        if (name.contains("rune") || name.contains("gilded"))
        {
            return 3.0;
        }
        if (name.contains("adamant"))
        {
            return 4.0;
        }
        if (name.contains("mithril") || name.contains("black"))
        {
            return 5.0;
        }
        if (name.contains("steel"))
        {
            return 6.0;
        }
        if (name.contains("iron"))
        {
            return 7.0;
        }
        if (name.contains("bronze"))
        {
            return 8.0;
        }
        return 3.0;
    }

    boolean isMouseOnGameCanvas()
    {
        java.awt.Point mouse = client.getMouseCanvasPosition();
        return mouse != null && mouse.x >= 0 && mouse.y >= 0
            && mouse.x < client.getCanvasWidth() && mouse.y < client.getCanvasHeight();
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
