package com.afkamethyst;

import net.runelite.api.WallObject;
import net.runelite.api.events.GameTick;

/**
 * Tracks one amethyst rock and learns the player's observed successful-mine
 * interval. The exact depletion threshold is hidden by the game, so this is
 * an adaptive estimate, not an exact timer.
 */
final class AfkAmethystRockTracker
{
    private WallObject currentRock;
    private int remainingMinimum;
    private int remainingMaximum;
    private int countdownTicks = -1;
    private int ticksSinceLastMine;
    private int miningGraceTicks;
    private static final int MINING_ACTIVITY_GRACE_TICKS = 300;
    private double ticksPerSuccessfulMine;
    private boolean hasPreviousMine;
    private boolean active;

    void targetRock(WallObject rock, boolean expertGloves)
    {
        if (rock == null)
        {
            return;
        }

        if (!sameRock(currentRock, rock))
        {
            currentRock = rock;
            remainingMinimum = expertGloves ? 3 : 2;
            remainingMaximum = expertGloves ? 4 : 3;
            active = true;
            recalculateCountdown();
        }
    }

    void onSuccessfulMine()
    {
        if (currentRock == null || !active)
        {
            return;
        }

        if (hasPreviousMine && ticksSinceLastMine > 0)
        {
            double observation = ticksSinceLastMine;
            ticksPerSuccessfulMine = ticksPerSuccessfulMine <= 0
                ? observation
                : (ticksPerSuccessfulMine * 0.65) + (observation * 0.35);
        }
        hasPreviousMine = true;
        ticksSinceLastMine = 0;

        remainingMinimum = Math.max(0, remainingMinimum - 1);
        remainingMaximum = Math.max(0, remainingMaximum - 1);
        recalculateCountdown();
    }

    private void recalculateCountdown()
    {
        if (ticksPerSuccessfulMine <= 0 || !active)
        {
            countdownTicks = -1;
            return;
        }

        double expectedRemaining = (remainingMinimum + remainingMaximum) / 2.0;
        countdownTicks = (int) Math.ceil(expectedRemaining * ticksPerSuccessfulMine);
    }

    void onGameTick(GameTick event, boolean mining)
    {
        if (!active)
        {
            return;
        }

        // Mining can go many failed rolls between successful amethyst harvests.
        // Keep the activity window long enough to measure that real interval;
        // a six-tick grace window incorrectly discarded most of the elapsed time.
        if (mining)
        {
            miningGraceTicks = MINING_ACTIVITY_GRACE_TICKS;
        }
        else if (miningGraceTicks > 0)
        {
            miningGraceTicks--;
        }
        else
        {
            return;
        }

        ticksSinceLastMine++;
        if (countdownTicks > 0)
        {
            countdownTicks--;
        }
    }

    void onRockDespawned(WallObject rock)
    {
        if (sameRock(currentRock, rock))
        {
            clear();
        }
    }

    private boolean sameRock(WallObject first, WallObject second)
    {
        return first != null && second != null
            && first.getId() == second.getId()
            && first.getWorldLocation() != null
            && first.getWorldLocation().equals(second.getWorldLocation());
    }

    void clear()
    {
        currentRock = null;
        remainingMinimum = 0;
        remainingMaximum = 0;
        countdownTicks = -1;
        ticksSinceLastMine = 0;
        miningGraceTicks = 0;
        hasPreviousMine = false;
        active = false;
    }

    WallObject getCurrentRock()
    {
        return currentRock;
    }

    String getRemainingText()
    {
        if (!active || currentRock == null)
        {
            return "";
        }
        return remainingMinimum == remainingMaximum
            ? Integer.toString(remainingMinimum)
            : remainingMinimum + "–" + remainingMaximum;
    }

    int getCountdownTicks()
    {
        return active ? countdownTicks : -1;
    }

    String getCountdownText()
    {
        if (!active || currentRock == null)
        {
            return "Waiting for mining";
        }
        if (remainingMaximum <= 0)
        {
            return "Rock depleting";
        }
        if (countdownTicks < 0)
        {
            return "Learning mining pace";
        }

        int seconds = (int) Math.ceil(countdownTicks * 0.6);
        return String.format("~%d:%02d", seconds / 60, seconds % 60);
    }
}
