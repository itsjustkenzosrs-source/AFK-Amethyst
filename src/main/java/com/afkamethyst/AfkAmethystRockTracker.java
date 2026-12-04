package com.afkamethyst;

import net.runelite.api.WallObject;
import net.runelite.api.events.GameTick;

/**
 * Tracks one specific amethyst wall. The count is a range because the game
 * chooses the depletion point randomly; the countdown is an expected-time
 * estimate based on the mining roll cadence and success probability.
 */
final class AfkAmethystRockTracker
{
    private WallObject currentRock;
    private int remainingMinimum;
    private int remainingMaximum;
    private int countdownTicks;
    private double ticksPerRoll = 3.0;
    private double successChance = 0.04;
    private boolean active;

    void targetRock(WallObject rock, boolean expertGloves, double rollTicks, int miningLevel)
    {
        if (rock == null)
        {
            return;
        }

        if (currentRock == null || !currentRock.equals(rock))
        {
            currentRock = rock;
            remainingMinimum = expertGloves ? 3 : 2;
            remainingMaximum = expertGloves ? 4 : 3;
            active = true;
        }

        ticksPerRoll = Math.max(2.0, rollTicks);
        // Published amethyst success rates are approximately 3.5% at 92
        // Mining and 4.3% at 99. Interpolate for the expected-time estimate.
        // Actual depletion remains random, so the overlay also shows a range.
        int effectiveLevel = Math.max(92, Math.min(110, miningLevel));
        successChance = 0.035 + ((effectiveLevel - 92) * (0.008 / 7.0));
        recalculateCountdown();
    }

    void onSuccessfulMine()
    {
        if (currentRock == null || !active)
        {
            return;
        }

        remainingMinimum = Math.max(0, remainingMinimum - 1);
        remainingMaximum = Math.max(0, remainingMaximum - 1);
        recalculateCountdown();
    }

    private void recalculateCountdown()
    {
        double expectedRemaining = (remainingMinimum + remainingMaximum) / 2.0;
        countdownTicks = (int) Math.ceil(expectedRemaining * ticksPerRoll / successChance);
    }

    void onGameTick(GameTick event)
    {
        if (active && countdownTicks > 0)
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
        remainingMinimum = 0;
        remainingMaximum = 0;
        countdownTicks = 0;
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

        int seconds = (int) Math.ceil(countdownTicks * 0.6);
        return String.format("~%d:%02d", seconds / 60, seconds % 60);
    }
}
