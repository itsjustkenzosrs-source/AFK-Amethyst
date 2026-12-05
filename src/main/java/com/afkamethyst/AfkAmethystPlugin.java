package com.afkamethyst;

import com.google.inject.Provides;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WallObject;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.InterfaceID;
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
    private static final int MINING_GRACE_TICKS = 3;

    // These are the wall-mining animations used by Calcified Rocks and other
    // wall deposits. The previous list contained Motherlode Mine animations.
    private static final Set<Integer> MINING_ANIMATIONS = Set.of(
        AnimationID.HUMAN_MINING_3A_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_ADAMANT_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_BLACK_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_BRONZE_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_CRYSTAL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_DRAGON_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_ZALCANO_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_NO_INFERNAL_WALL,
        AnimationID.HUMAN_MINING_DRAGON_PICKAXE_PRETTY_WALL,
        AnimationID.HUMAN_MINING_GILDED_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_INFERNAL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_IRON_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_MITHRIL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_RUNE_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_STEEL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_LEAGUE_TRAILBLAZER_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL_WALL
    );

    @Inject private Client client;
    @Inject private AfkAmethystConfig config;
    @Inject private OverlayManager overlayManager;
    @Inject private AfkAmethystOverlay overlay;
    @Inject private AfkAmethystFullscreenOverlay fullscreenOverlay;
    @Inject private AfkAmethystChiselReminderOverlay chiselReminderOverlay;
    @Inject private AfkAmethystRockOverlay rockOverlay;

    private boolean chiselReminderVisible;
    private boolean nearAmethystRocks;
    private boolean sessionInitialized;
    private boolean activelyMining;
    private int miningGraceTicks;

    private final AfkAmethystSession session = new AfkAmethystSession();
    private final AfkAmethystRockTracker rockTracker = new AfkAmethystRockTracker();

    @Override
    protected void startUp()
    {
        sessionInitialized = false;
        activelyMining = false;
        miningGraceTicks = 0;
        rockTracker.clear();
        // Use the Calcified Rocks-style centered overlay instead of the old
        // compact panel plus oversized fullscreen panel.
        overlayManager.add(fullscreenOverlay);
        overlayManager.add(chiselReminderOverlay);
        overlayManager.add(rockOverlay);
        log.info("AFK Amethyst started");
    }

    @Override
    protected void shutDown()
    {
        overlayManager.remove(overlay);
        overlayManager.remove(fullscreenOverlay);
        overlayManager.remove(chiselReminderOverlay);
        overlayManager.remove(rockOverlay);
        chiselReminderVisible = false;
        nearAmethystRocks = false;
        sessionInitialized = false;
        activelyMining = false;
        miningGraceTicks = 0;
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
            rockTracker.onSuccessfulMine();
        }
    }

    @Subscribe
    public void onMenuOptionClicked(MenuOptionClicked event)
    {
        if (!"Mine".equalsIgnoreCase(event.getMenuOption()) || !isObjectOption(event.getMenuAction()))
        {
            return;
        }

        int objectId = event.getId();
        if (objectId != AMETHYST_WALL_ID && objectId != AMETHYST_WALL_ALT_ID)
        {
            return;
        }

        Player player = client.getLocalPlayer();
        if (player == null || player.getWorldLocation() == null)
        {
            return;
        }

        int sceneX = event.getParam0();
        int sceneY = event.getParam1();
        int plane = player.getWorldLocation().getPlane();
        Tile[][][] tiles = player.getWorldView().getScene().getTiles();
        if (plane < 0 || plane >= tiles.length || sceneX < 0 || sceneX >= tiles[plane].length
            || tiles[plane][sceneX] == null || sceneY < 0 || sceneY >= tiles[plane][sceneX].length)
        {
            return;
        }

        Tile tile = tiles[plane][sceneX][sceneY];
        WallObject wall = tile == null ? null : tile.getWallObject();
        if (wall != null && wall.getId() == objectId)
        {
            rockTracker.targetRock(wall, hasExpertMiningGloves());
        }
    }

    private boolean isObjectOption(MenuAction action)
    {
        return action == MenuAction.GAME_OBJECT_FIRST_OPTION
            || action == MenuAction.GAME_OBJECT_SECOND_OPTION
            || action == MenuAction.GAME_OBJECT_THIRD_OPTION
            || action == MenuAction.GAME_OBJECT_FOURTH_OPTION
            || action == MenuAction.GAME_OBJECT_FIFTH_OPTION;
    }

    @Subscribe
    public void onWallObjectDespawned(WallObjectDespawned event)
    {
        rockTracker.onRockDespawned(event.getWallObject());
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        if (!sessionInitialized)
        {
            session.reset(client.getSkillExperience(Skill.MINING), client.getSkillExperience(Skill.CRAFTING));
            session.initializeInventory(client.getItemContainer(InventoryID.INV));
            sessionInitialized = true;
        }

        session.onGameTick(event);
        Player player = client.getLocalPlayer();
        boolean miningAnimation = player != null && MINING_ANIMATIONS.contains(player.getAnimation());
        if (miningAnimation)
        {
            miningGraceTicks = MINING_GRACE_TICKS;
        }
        else if (miningGraceTicks > 0)
        {
            miningGraceTicks--;
        }
        activelyMining = miningGraceTicks > 0;

        // Keep the learned interval running through failed mining rolls, but
        // stop it shortly after the player leaves the mining animation.
        rockTracker.onGameTick(event, activelyMining);
        updateNearbyAmethystRocks();
        updateChiselReminder();
    }

    boolean isPlayerNearTrackedRock()
    {
        Player player = client.getLocalPlayer();
        WallObject rock = rockTracker.getCurrentRock();
        if (player == null || player.getWorldLocation() == null || rock == null || rock.getWorldLocation() == null)
        {
            return false;
        }
        return player.getWorldLocation().distanceTo(rock.getWorldLocation()) <= 2;
    }

    boolean isActivelyMining()
    {
        return activelyMining;
    }

    boolean isMouseOnGameCanvas()
    {
        net.runelite.api.Point mouse = client.getMouseCanvasPosition();
        if (mouse == null)
        {
            return false;
        }

        Widget[] viewports = {
            client.getWidget(InterfaceID.Toplevel.OVERLAY_HUD),
            client.getWidget(InterfaceID.ToplevelOsrsStretch.HUD_CONTAINER_FRONT),
            client.getWidget(InterfaceID.ToplevelPreEoc.HUD_CONTAINER_FRONT)
        };
        for (Widget viewport : viewports)
        {
            if (viewport != null && viewport.getBounds() != null
                && viewport.getBounds().contains(mouse.getX(), mouse.getY()))
            {
                return true;
            }
        }
        return false;
    }

    private void updateNearbyAmethystRocks()
    {
        nearAmethystRocks = false;
        Player player = client.getLocalPlayer();
        if (player == null || player.getLocalLocation() == null || player.getWorldLocation() == null)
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
                    nearAmethystRocks = true;
                    return;
                }
            }
        }
    }

    boolean isNearAmethystRocks()
    {
        return nearAmethystRocks;
    }

    private void updateChiselReminder()
    {
        chiselReminderVisible = false;
        if (!config.enhancedUtilities() || !nearAmethystRocks)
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
        chiselReminderVisible = true;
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

    AfkAmethystConfig getConfig() { return config; }
    AfkAmethystSession getSession() { return session; }
    AfkAmethystRockTracker getRockTracker() { return rockTracker; }
}
