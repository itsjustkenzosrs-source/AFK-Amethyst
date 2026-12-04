package com.afkamethyst;

import net.runelite.api.WallObject;
import net.runelite.api.events.GameTick;

/**
 * Estimates how long the currently targeted amethyst wall can continue
 * producing ore before the player should move to another rock.
 *
 * The estimate uses the observed interval between successful mines and the
 * average depletion point. It does not use the separate 75-second respawn.
 */
final class AfkAmethystRockTracker
{
    private static final int DEFAULT_ACTION_TICKS = 8;
    private static final double NORMAL_EXPECTED_MINES = 2.5;
    private static final double EXPERT_EXPECTED_MINES = 3.5;

    private WallObject currentRock;
    private int successfulMines;
    private double expectedMines = NORMAL_EXPECTED_MINES;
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
            expectedMines = expertGloves ? EXPERT_EXPECTED_MINES : NORMAL_EXPECTED_MINES;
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
            estimatedActionTicks = observedIntervals == 0
                ? ticksSinceLastSuccess
                : Math.max(2, (estimatedActionTicks * 2 + ticksSinceLastSuccess) / 3);
            observedIntervals++;
        }

        successfulMines++;
        ticksSinceLastSuccess = 0;

        // Amethyst typically depletes after 2-3 successful mines, or 3-4
        // with Expert Mining Gloves. Use the midpoint as an estimate rather
        // than assuming every rock always survives to the maximum.
        double actionsRemaining = Math.max(0.0, expectedMines - successfulMines);
        countdownTicks = (int) Math.ceil(estimatedActionTicks * actionsRemaining);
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

        if (countdownTicks <= 0)
        {
            return "Click another rock";
        }

        int seconds = (int) Math.ceil(countdownTicks * 0.6);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
