package com.afkamethyst;

import net.runelite.api.WallObject;
import net.runelite.api.events.GameTick;

/**
 * Estimates the time until the currently targeted amethyst wall is depleted.
 * The estimate is based on observed successful mining intervals, not the
 * separate 75-second respawn delay.
 */
final class AfkAmethystRockTracker
{
    private static final int DEFAULT_ACTION_TICKS = 8;
    private static final int NORMAL_MAX_ORES = 3;
    private static final int EXPERT_MAX_ORES = 4;

    private WallObject currentRock;
    private int successfulMines;
    private int maxOres = NORMAL_MAX_ORES;
    private int ticksSinceLastSuccess;
    private int estimatedActionTicks = DEFAULT_ACTION_TICKS;
    private int countdownTicks;
    private int observedIntervals;
    private boolean active;

    void targetRock(WallObject rock, boolean expertGloves)
    {
        if (rock == null)
        {
            return;
        }

        if (currentRock == null || !currentRock.equals(rock))
        {
            currentRock = rock;
            successfulMines = 0;
            maxOres = expertGloves ? EXPERT_MAX_ORES : NORMAL_MAX_ORES;
            ticksSinceLastSuccess = 0;
            countdownTicks = 0;
            observedIntervals = 0;
            estimatedActionTicks = DEFAULT_ACTION_TICKS;
            active = false;
        }
    }

    void onSuccessfulMine()
    {
        if (currentRock == null)
        {
            return;
        }

        if (active && ticksSinceLastSuccess > 0)
        {
            // Smooth out occasional tick delays while adapting to the player's
            // actual mining rate and equipment.
            estimatedActionTicks = observedIntervals == 0
                ? ticksSinceLastSuccess
                : Math.max(2, (estimatedActionTicks * 2 + ticksSinceLastSuccess) / 3);
            observedIntervals++;
        }

        successfulMines++;
        ticksSinceLastSuccess = 0;
        int estimatedActionsRemaining = Math.max(0, maxOres - successfulMines);
        countdownTicks = estimatedActionTicks * estimatedActionsRemaining;
        active = true;
    }

    void onGameTick(GameTick event)
    {
        if (!active)
        {
            return;
        }

        ticksSinceLastSuccess++;
        if (countdownTicks > 0)
        {
            countdownTicks--;
        }
    }

    void onRockDespawned(WallObject rock)
    {
        if (currentRock != null && currentRock.equals(rock))
        {
            clear();
        }
    }

    void clear()
    {
        currentRock = null;
        successfulMines = 0;
        countdownTicks = 0;
        ticksSinceLastSuccess = 0;
        active = false;
    }

    int getCountdownTicks()
    {
        return active ? countdownTicks : -1;
    }

    String getCountdownText()
    {
        if (!active)
        {
            return "Waiting for mining";
        }

        int seconds = (int) Math.ceil(countdownTicks * 0.6);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
