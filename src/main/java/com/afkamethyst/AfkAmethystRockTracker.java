package com.afkamethyst;

import net.runelite.api.WallObject;
import net.runelite.api.events.GameTick;
import java.util.HashMap;
import java.util.Map;

/**
 * Tracks the estimated remaining yield of the selected amethyst wall and
 * learns the full elapsed interval between successful amethyst messages.
 * The exact depletion threshold is hidden by the game, so this is an estimate.
 */
final class AfkAmethystRockTracker
{
    private WallObject currentRock;
    private int remainingMinimum;
    private int remainingMaximum;
    private int countdownTicks = -1;
    private int ticksSinceLastMine;
    private double ticksPerSuccessfulMine;
    private final Map<Integer, Double> ticksPerPickaxeAnimation = new HashMap<>();
    private int lastPickaxeAnimation = -1;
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
        if (lastPickaxeAnimation != -1)
        {
            double pickaxePace = ticksPerPickaxeAnimation.getOrDefault(lastPickaxeAnimation, 0.0);
            ticksPerPickaxeAnimation.put(lastPickaxeAnimation, pickaxePace <= 0
                ? ticksSinceLastMine
                : (pickaxePace * 0.65) + (ticksSinceLastMine * 0.35));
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
        double learnedPace = lastPickaxeAnimation == -1
            ? ticksPerSuccessfulMine
            : ticksPerPickaxeAnimation.getOrDefault(lastPickaxeAnimation, ticksPerSuccessfulMine);
        countdownTicks = (int) Math.ceil(expectedRemaining * learnedPace);
    }

    void onGameTick(GameTick event, int miningAnimation)
    {
        if (!active)
        {
            return;
        }

        // Count every tick between successful mine messages, including failed
        // rolls and gaps between animations. Remember the latest pickaxe
        // animation so each tool can build its own observed mining pace.
        if (miningAnimation != -1 && lastPickaxeAnimation != miningAnimation)
        {
            lastPickaxeAnimation = miningAnimation;
            recalculateCountdown();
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
            // Forget this wall's remaining-yield estimate, but keep the
            // learned mining pace for the next wall in the same session.
            currentRock = null;
            remainingMinimum = 0;
            remainingMaximum = 0;
            countdownTicks = -1;
            active = false;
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
        ticksPerSuccessfulMine = 0;
        hasPreviousMine = false;
        ticksPerPickaxeAnimation.clear();
        lastPickaxeAnimation = -1;
        active = false;
    }

    WallObject getCurrentRock() { return currentRock; }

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
            return "";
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
