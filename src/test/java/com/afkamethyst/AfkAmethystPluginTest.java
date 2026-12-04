package com.afkamethyst;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class AfkAmethystPluginTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(AfkAmethystPlugin.class);
        RuneLite.main(args);
    }
}
