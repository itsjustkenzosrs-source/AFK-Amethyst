package com.afkamethyst;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InventoryID;

/**
 * Tracks statistics for the current plugin session only.
 */
final class AfkAmethystSession
{
    static final int AMETHYST_ID = 21347;
    static final int AMETHYST_ARROW_ID = 21326;
    static final int AMETHYST_ARROW_TIPS_ID = 21350;
    static final int AMETHYST_DART_ID = 25849;
    static final int AMETHYST_DART_TIP_ID = 25853;

    private final Map<Integer, Integer> previousInventory = new HashMap<>();
    private boolean inventoryInitialized;
    private int startingMiningXp = -1;
    private int miningXpGained;
    private int amethystMined;
    private int arrowTipsMade;
    private int dartTipsMade;
    private int inventorySlotsRemaining = 28;
    private long firstMiningXpAt;

    void reset(int currentMiningXp)
    {
        previousInventory.clear();
        inventoryInitialized = false;
        startingMiningXp = currentMiningXp;
        miningXpGained = 0;
        amethystMined = 0;
        arrowTipsMade = 0;
        dartTipsMade = 0;
        inventorySlotsRemaining = 28;
        firstMiningXpAt = 0L;
    }

    void onStatChanged(StatChanged event)
    {
        if (event.getSkill() != Skill.MINING)
        {
            return;
        }

        if (startingMiningXp < 0)
        {
            startingMiningXp = event.getXp();
        }

        miningXpGained = Math.max(0, event.getXp() - startingMiningXp);
        if (miningXpGained > 0 && firstMiningXpAt == 0L)
        {
            firstMiningXpAt = System.currentTimeMillis();
        }
    }

    void initializeInventory(ItemContainer container)
    {
        snapshotInventory(container, false);
    }

    void onInventoryChanged(ItemContainerChanged event)
    {
        if (event.getContainerId() == InventoryID.INV)
        {
            snapshotInventory(event.getItemContainer(), true);
        }
    }

    private void snapshotInventory(ItemContainer container, boolean countProduction)
    {
        Map<Integer, Integer> current = new HashMap<>();
        int occupiedSlots = 0;

        if (container != null)
        {
            for (Item item : container.getItems())
            {
                if (item == null || item.getId() <= 0 || item.getQuantity() <= 0)
                {
                    continue;
                }

                occupiedSlots++;
                current.merge(item.getId(), item.getQuantity(), Integer::sum);
            }
        }

        inventorySlotsRemaining = Math.max(0, 28 - occupiedSlots);

        if (countProduction && inventoryInitialized)
        {
            amethystMined += positiveDifference(current, previousInventory, AMETHYST_ID);
            arrowTipsMade += positiveDifference(current, previousInventory, AMETHYST_ARROW_TIPS_ID);
            dartTipsMade += positiveDifference(current, previousInventory, AMETHYST_DART_TIP_ID);
        }

        previousInventory.clear();
        previousInventory.putAll(current);
        inventoryInitialized = true;
    }

    private int positiveDifference(Map<Integer, Integer> current, Map<Integer, Integer> previous, int itemId)
    {
        return Math.max(0, current.getOrDefault(itemId, 0) - previous.getOrDefault(itemId, 0));
    }

    int getMiningXpGained()
    {
        return miningXpGained;
    }

    int getAmethystMined()
    {
        return amethystMined;
    }

    int getArrowTipsMade()
    {
        return arrowTipsMade;
    }

    int getDartTipsMade()
    {
        return dartTipsMade;
    }

    int getInventorySlotsRemaining()
    {
        return inventorySlotsRemaining;
    }

    int getMiningXpPerHour()
    {
        if (miningXpGained <= 0 || firstMiningXpAt == 0L)
        {
            return 0;
        }

        long elapsedMillis = Math.max(1L, System.currentTimeMillis() - firstMiningXpAt);
        return (int) (miningXpGained * 3_600_000L / elapsedMillis);
    }
}
