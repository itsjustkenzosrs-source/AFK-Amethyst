package com.afkamethyst;

import net.runelite.api.WallObject;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import java.lang.reflect.Proxy;

import static org.junit.Assert.*;

public class AfkAmethystRockTrackerTest
{
    private WallObject rock(int id, int x, int y)
    {
        WorldPoint location = new WorldPoint(x, y, 0);
        return (WallObject) Proxy.newProxyInstance(
            WallObject.class.getClassLoader(),
            new Class<?>[]{WallObject.class},
            (proxy, method, args) -> {
                switch (method.getName())
                {
                    case "getId":
                        return id;
                    case "getWorldLocation":
                        return location;
                    case "toString":
                        return "Amethyst rock " + id + " at " + location;
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "equals":
                        return proxy == args[0];
                    default:
                        return null;
                }
            });
    }

    @Test
    public void startsWithNormalRockRange()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);
        assertEquals("2–3", tracker.getRemainingText());
    }

    @Test
    public void expertGlovesIncreaseInitialRange()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), true);
        assertEquals("3–4", tracker.getRemainingText());
    }

    @Test
    public void successfulMineDecrementsSameRockWithoutRetargetReset()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);
        tracker.onSuccessfulMine();
        tracker.targetRock(rock(11388, 10, 20), true);
        assertEquals("1–2", tracker.getRemainingText());
    }

    @Test
    public void switchingRockStartsFreshRange()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);
        tracker.onSuccessfulMine();
        tracker.targetRock(rock(11388, 11, 20), false);
        assertEquals("2–3", tracker.getRemainingText());
    }

    @Test
    public void onlyMatchingRockDespawnClearsTracker()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);
        tracker.onRockDespawned(rock(11388, 11, 20));
        assertEquals("2–3", tracker.getRemainingText());

        tracker.onRockDespawned(rock(11388, 10, 20));
        assertEquals("", tracker.getRemainingText());
        assertNull(tracker.getCurrentRock());
    }

    @Test
    public void learnsObservedSuccessfulMineInterval()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);

        for (int i = 0; i < 10; i++)
        {
            tracker.onGameTick(null, 100);
        }
        tracker.onSuccessfulMine();

        for (int i = 0; i < 10; i++)
        {
            tracker.onGameTick(null, 100);
        }
        tracker.onSuccessfulMine();

        assertTrue(tracker.getCountdownTicks() > 0);
        assertTrue(tracker.getCountdownText().startsWith("~"));
    }
    @Test
    public void countsLongFailedRollGapsBetweenSuccessfulMines()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);

        // A real mining cycle contains repeated pickaxe animations, even when
        // an individual attempt does not produce an amethyst.
        for (int i = 0; i < 50; i++)
        {
            tracker.onGameTick(null, i % 3 == 0 ? 100 : -1);
        }
        tracker.onSuccessfulMine();

        for (int i = 0; i < 50; i++)
        {
            tracker.onGameTick(null, i % 3 == 0 ? 100 : -1);
        }
        tracker.onSuccessfulMine();

        assertTrue("The tracker should learn the full interval, not just the short animation window",
            tracker.getCountdownTicks() >= 25);
    }

    @Test
    public void keepsSeparateLearnedPaceForDifferentPickaxes()
    {
        AfkAmethystRockTracker tracker = new AfkAmethystRockTracker();
        tracker.targetRock(rock(11388, 10, 20), false);

        for (int i = 0; i < 12; i++) tracker.onGameTick(null, 100);
        tracker.onSuccessfulMine();
        for (int i = 0; i < 12; i++) tracker.onGameTick(null, 100);
        tracker.onSuccessfulMine();

        for (int i = 0; i < 6; i++) tracker.onGameTick(null, 200);
        tracker.onSuccessfulMine();
        for (int i = 0; i < 6; i++) tracker.onGameTick(null, 200);
        tracker.onSuccessfulMine();

        tracker.targetRock(rock(11388, 11, 20), false);
        tracker.onGameTick(null, 100);
        int slowerPickaxeEstimate = tracker.getCountdownTicks();
        tracker.onGameTick(null, 200);
        int fasterPickaxeEstimate = tracker.getCountdownTicks();

        assertTrue("The estimate should use the slower pickaxe's learned interval",
            slowerPickaxeEstimate > fasterPickaxeEstimate);
    }
}
